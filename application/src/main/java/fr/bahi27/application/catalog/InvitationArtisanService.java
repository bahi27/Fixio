package fr.bahi27.application.catalog;

import fr.bahi27.application.notification.LiensApplication;
import fr.bahi27.application.user.ConfirmationEmailService;
import fr.bahi27.application.user.InscriptionCommand;
import fr.bahi27.application.user.InscriptionService;
import fr.bahi27.domain.catalog.InvitationArtisan;
import fr.bahi27.domain.catalog.InvitationArtisanRepository;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.user.JetonService;
import fr.bahi27.domain.user.Role;
import java.time.Instant;
import java.util.List;

/**
 * L'administrateur prepare la fiche d'un artisan et lui envoie un lien ; aucun compte n'existe tant
 * que l'artisan ne l'a pas confirmee lui-meme.
 */
public class InvitationArtisanService {

  /** Meme message pour un lien inconnu, expire ou deja utilise : rien n'est revele. */
  static final String LIEN_INVALIDE = "Ce lien n'est plus valable";

  private final InvitationArtisanRepository invitationRepository;
  private final ProfilArtisanService profilArtisanService;
  private final InscriptionService inscriptionService;
  private final ConfirmationEmailService confirmationEmailService;
  private final JetonService jetonService;
  private final LiensApplication liens;
  private final Transaction transaction;

  public InvitationArtisanService(
      InvitationArtisanRepository invitationRepository,
      ProfilArtisanService profilArtisanService,
      InscriptionService inscriptionService,
      ConfirmationEmailService confirmationEmailService,
      JetonService jetonService,
      LiensApplication liens,
      Transaction transaction) {
    this.invitationRepository = invitationRepository;
    this.profilArtisanService = profilArtisanService;
    this.inscriptionService = inscriptionService;
    this.confirmationEmailService = confirmationEmailService;
    this.jetonService = jetonService;
    this.liens = liens;
    this.transaction = transaction;
  }

  /**
   * Une nouvelle invitation pour le meme SIRET remplace l'ancienne, dont le lien ne marche plus.
   */
  public InvitationEnvoyable inviter(InvitationCommand commande) {
    String jeton = jetonService.generer();
    InvitationArtisan invitation = preparer(commande, jetonService.empreinte(jeton));
    ResultatAnnuaire annuaire =
        profilArtisanService.controlerAvantInvitation(
            invitation.numeroSiret(), invitation.specialiteId());
    transaction.executer(
        () -> {
          invitationRepository.supprimerParSiret(invitation.numeroSiret());
          return invitationRepository.sauvegarder(invitation);
        });
    return new InvitationEnvoyable(liens.invitationArtisan(jeton), annuaire);
  }

  private static InvitationArtisan preparer(InvitationCommand commande, String empreinte) {
    return new InvitationArtisan(
        null,
        empreinte,
        commande.numeroSiret(),
        commande.telephone(),
        commande.nomAffichage(),
        commande.villeIntervention(),
        commande.specialiteId(),
        Instant.now().plus(InvitationArtisan.VALIDITE));
  }

  public InvitationArtisan consulter(String jeton) {
    return invitationRepository
        .trouverParEmpreinte(jetonService.empreinte(jeton))
        .filter(invitation -> !invitation.estExpiree(Instant.now()))
        .orElseThrow(() -> new RegleMetierException(LIEN_INVALIDE));
  }

  /** Cree le compte et le profil ensemble ; l'email de confirmation part apres la transaction. */
  public void accepter(String jeton, AcceptationInvitationCommand commande) {
    Long utilisateurId = transaction.executer(() -> creerArtisan(consulter(jeton), commande));
    confirmationEmailService.envoyer(utilisateurId);
  }

  private Long creerArtisan(InvitationArtisan fiche, AcceptationInvitationCommand ajout) {
    Long utilisateurId = inscriptionService.creer(versInscription(fiche, ajout)).getId();
    profilArtisanService.creer(
        utilisateurId,
        new CreationProfilCommand(
            fiche.nomAffichage(), fiche.numeroSiret(), fiche.villeIntervention(), null));
    profilArtisanService.definirSpecialites(
        utilisateurId,
        List.of(
            new SpecialiteArtisanCommand(
                fiche.specialiteId(),
                ajout.tarifHoraireIndicatifCentimes(),
                ajout.anneesExperience(),
                null)));
    invitationRepository.supprimerParSiret(fiche.numeroSiret());
    return utilisateurId;
  }

  private static InscriptionCommand versInscription(
      InvitationArtisan fiche, AcceptationInvitationCommand ajout) {
    return new InscriptionCommand(
        ajout.email(),
        ajout.motDePasse(),
        ajout.nom(),
        ajout.prenom(),
        fiche.telephone(),
        Role.ARTISAN);
  }
}
