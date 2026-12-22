package fr.bahi27.application.payment;

import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.mission.Participation;
import fr.bahi27.application.mission.ParticipationMission;
import fr.bahi27.application.notification.LiensApplication;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.domain.payment.DemandePaiement;
import fr.bahi27.domain.payment.Paiement;
import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.PaiementMissionRepository;
import fr.bahi27.domain.payment.SessionPaiement;
import fr.bahi27.domain.payment.StatutPaiement;
import fr.bahi27.domain.payment.StatutTransfert;
import fr.bahi27.domain.payment.TransfertArtisan;
import java.time.Instant;
import java.util.Optional;

/**
 * Paiement d'une mission par son client : ouvert chez le prestataire, garde en sequestre, libere a
 * la fin confirmee. Les appels au prestataire se font hors transaction.
 */
public class SequestreService {

  static final String INDISPONIBLE = "Le paiement en ligne n'est pas active";
  static final String NON_ACTIVE = "Seule une mission planifiee ou en cours se paie";
  static final String NON_TERMINEE = "La mission n'est pas terminee";
  static final String A_PAYER = "La mission doit etre payee avant de commencer";

  private final PaiementMissionRepository paiements;
  private final ParticipationMission participation;
  private final ProfilArtisanService profils;
  private final Paiement prestataire;
  private final Transaction transaction;
  private final LiensApplication liens;
  private final Versements versements;

  /** Versement des fonds liberes a l'artisan, et journal des actions d'argent. */
  public record Versements(VersementService service, CompteVersementService comptes, Audit audit) {}

  public SequestreService(
      PaiementMissionRepository paiements,
      ParticipationMission participation,
      ProfilArtisanService profils,
      Paiement prestataire,
      Transaction transaction,
      LiensApplication liens,
      Versements versements) {
    this.paiements = paiements;
    this.participation = participation;
    this.profils = profils;
    this.prestataire = prestataire;
    this.transaction = transaction;
    this.liens = liens;
    this.versements = versements;
  }

  /** Faux sans prestataire configure : le site ne propose alors pas de payer. */
  public boolean estActif() {
    return prestataire.actif();
  }

  /** Ouvre une session de paiement et donne la page ou envoyer le client. */
  public SessionPaiement payer(Long clientId, Long missionId) {
    if (!prestataire.actif()) {
      throw new RegleMetierException(INDISPONIBLE);
    }
    PaiementMission paiement = transaction.executer(() -> aPayer(clientId, missionId));
    String page = liens.missionClient(missionId);
    SessionPaiement session =
        prestataire.ouvrir(
            new DemandePaiement(
                paiement.getId(),
                paiement.getMontantCentimes(),
                "Mission n° " + missionId,
                page + "?paiement=retour",
                page));
    transaction.executer(() -> enregistrerSession(paiement.getId(), session));
    return session;
  }

  private PaiementMission aPayer(Long clientId, Long missionId) {
    Participation sienne = participation.duClient(clientId, missionId);
    if (!sienne.mission().estActive()) {
      throw new RegleMetierException(NON_ACTIVE);
    }
    Optional<PaiementMission> existant = paiements.trouverParMission(missionId);
    if (existant.isPresent()) {
      if (existant.get().getStatut() != StatutPaiement.EN_ATTENTE) {
        throw new RegleMetierException(PaiementMission.DEJA_PAYE);
      }
      return existant.get();
    }
    return paiements.sauvegarder(
        PaiementMission.demander(
            missionId,
            clientId,
            sienne.profilArtisanId(),
            sienne.mission().getPrixFinalCentimes(),
            Instant.now()));
  }

  /** La simulation de developpement accepte le paiement sans redirection. */
  private PaiementMission enregistrerSession(Long paiementId, SessionPaiement session) {
    PaiementMission paiement = paiements.trouverParId(paiementId).orElseThrow();
    paiement.ouvrirSession(session.id());
    if (session.payee()) {
      Instant maintenant = Instant.now();
      paiement.confirmerPaye(session.id(), maintenant);
      versements
          .audit()
          .enregistrer(
              EvenementAudit.nouveau(
                  Acteur.systeme(), ActionAudit.PAIEMENT_RECU, paiementId, null, maintenant));
    }
    return paiements.sauvegarder(paiement);
  }

  public SuiviPaiement consulterPourClient(Long clientId, Long missionId) {
    return transaction.executer(() -> suivre(participation.duClient(clientId, missionId)));
  }

  public SuiviPaiement consulterPourArtisan(Long utilisateurId, Long missionId) {
    return transaction.executer(() -> suivre(participation.deLArtisan(utilisateurId, missionId)));
  }

  /** Le compte de l'artisan compte meme avant le paiement : le client sait a quoi s'attendre. */
  private SuiviPaiement suivre(Participation sienne) {
    PaiementMission paiement = paiements.trouverParMission(sienne.mission().getId()).orElse(null);
    StatutTransfert versement =
        paiement == null
            ? null
            : versements
                .service()
                .duPaiement(paiement.getId())
                .map(TransfertArtisan::getStatut)
                .orElse(null);
    return new SuiviPaiement(
        paiement, versement, versements.comptes().estActifPourProfil(sienne.profilArtisanId()));
  }

  public PageResultat<PaiementMission> listerPourArtisan(Long utilisateurId, PageRequete page) {
    return transaction.executer(
        () -> {
          Long profilId = profils.consulterHabilitation(utilisateurId).profilId();
          return paiements.trouverParArtisan(profilId, page);
        });
  }

  /** Versements de l'artisan connecte, les plus recents d'abord ; vide sans profil. */
  public PageResultat<TransfertArtisan> listerVersementsPourArtisan(
      Long utilisateurId, PageRequete page) {
    Long profilId =
        transaction.executer(() -> profils.consulterHabilitation(utilisateurId).profilId());
    return versements.service().listerPourArtisan(profilId, page);
  }

  /** Pas encore de versement ou mission d'un autre artisan : introuvable dans les deux cas. */
  public TransfertArtisan consulterVersementPourArtisan(Long utilisateurId, Long missionId) {
    return transaction.executer(
        () -> {
          participation.deLArtisan(utilisateurId, missionId);
          return paiements
              .trouverParMission(missionId)
              .flatMap(paiement -> versements.service().duPaiement(paiement.getId()))
              .orElseThrow(() -> new RessourceIntrouvableException("Versement introuvable"));
        });
  }

  /**
   * Le client confirme la fin : les fonds sont liberes et le transfert a l'artisan est prepare dans
   * la meme transaction, puis tente aussitot apres.
   */
  public PaiementMission confirmerFin(Acteur client, Long missionId) {
    Liberation liberation = transaction.executer(() -> liberer(client, missionId));
    liberation.transfertId().ifPresent(versements.service()::tenter);
    return transaction.executer(
        () -> paiements.trouverParId(liberation.paiementId()).orElseThrow());
  }

  /** Fonds liberes, et transfert prepare s'il y a un prestataire actif. */
  record Liberation(Long paiementId, Optional<Long> transfertId) {}

  private Liberation liberer(Acteur client, Long missionId) {
    Participation sienne = participation.duClient(client.utilisateurId(), missionId);
    if (sienne.mission().getStatut() != StatutMission.TERMINEE) {
      throw new RegleMetierException(NON_TERMINEE);
    }
    PaiementMission paiement =
        paiements
            .trouverParMission(missionId)
            .orElseThrow(() -> new RegleMetierException(PaiementMission.NON_PAYE));
    Instant maintenant = Instant.now();
    paiement.libererParLeClient(maintenant);
    PaiementMission libere = paiements.sauvegarder(paiement);
    versements
        .audit()
        .enregistrer(
            EvenementAudit.nouveau(
                client, ActionAudit.PAIEMENT_LIBERE, libere.getId(), null, maintenant));
    return new Liberation(libere.getId(), versements.service().preparer(libere));
  }

  /** Regle des missions : sans prestataire actif, rien n'est exige. */
  public void exigerPaye(Long missionId) {
    if (!prestataire.actif()) {
      return;
    }
    boolean paye =
        paiements.trouverParMission(missionId).filter(PaiementMission::estPaye).isPresent();
    if (!paye) {
      throw new RegleMetierException(A_PAYER);
    }
  }
}
