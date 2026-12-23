package fr.bahi27.application.payment;

import fr.bahi27.application.catalog.HabilitationArtisan;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.notification.LiensApplication;
import fr.bahi27.domain.common.AccesInterditException;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.payment.CompteVersement;
import fr.bahi27.domain.payment.CompteVersementRepository;
import fr.bahi27.domain.payment.EtatCompteVersement;
import fr.bahi27.domain.payment.Paiement;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.time.Instant;
import java.util.Optional;

/**
 * Compte de versement de l'artisan chez le prestataire : creation, lien d'inscription, etat relu.
 * L'artisan saisit son identite et son compte bancaire chez le prestataire, jamais chez nous. Les
 * appels au prestataire se font hors transaction.
 */
public class CompteVersementService {

  static final String INDISPONIBLE = "Le paiement en ligne n'est pas active";
  static final String NON_VERIFIE = "Profil artisan non verifie";

  private final CompteVersementRepository comptes;
  private final ProfilArtisanService profils;
  private final Paiement prestataire;
  private final LiensApplication liens;
  private final Audit audit;
  private final Transaction transaction;
  private final UtilisateurRepository utilisateurs;

  /** Ou trouver l'artisan : son profil, et son adresse e-mail exigee par le prestataire. */
  public record Artisans(ProfilArtisanService profils, UtilisateurRepository utilisateurs) {}

  public CompteVersementService(
      CompteVersementRepository comptes,
      Artisans artisans,
      Paiement prestataire,
      LiensApplication liens,
      Audit audit,
      Transaction transaction) {
    this.comptes = comptes;
    this.profils = artisans.profils();
    this.utilisateurs = artisans.utilisateurs();
    this.prestataire = prestataire;
    this.liens = liens;
    this.audit = audit;
    this.transaction = transaction;
  }

  /** Faux sans prestataire configure : le site ne propose alors rien. */
  public boolean estActif() {
    return prestataire.actif();
  }

  /** Vide tant que l'artisan n'a pas demande a recevoir ses paiements. */
  public Optional<CompteVersement> consulter(Long utilisateurId) {
    return transaction.executer(
        () -> {
          Long profilId = profils.consulterHabilitation(utilisateurId).profilId();
          return profilId == null ? Optional.empty() : comptes.trouverParProfilArtisan(profilId);
        });
  }

  /**
   * Cree le compte s'il n'existe pas, puis rend un lien d'inscription neuf. Deux demandes croisees
   * envoient la meme cle d'idempotence : le prestataire rend le meme compte. Il rejoue une creation
   * reussie mais refait une creation refusee : un refus ne bloque pas l'essai suivant. La cle
   * change de prefixe avec l'API des comptes, pour ne jamais retomber sur une reponse de
   * l'ancienne.
   */
  public String activer(Acteur artisan) {
    if (!prestataire.actif()) {
      throw new RegleMetierException(INDISPONIBLE);
    }
    Long profilId = profilVerifie(artisan.utilisateurId());
    CompteVersement compte =
        transaction
            .executer(() -> comptes.trouverParProfilArtisan(profilId))
            .orElseGet(() -> ouvrir(artisan, profilId));
    return prestataire.lienActivation(
        compte.getCompteExterne(), liens.versementsRetour(), liens.versementsRafraichir());
  }

  private Long profilVerifie(Long utilisateurId) {
    HabilitationArtisan habilitation =
        transaction.executer(() -> profils.consulterHabilitation(utilisateurId));
    if (habilitation.profilId() == null || !habilitation.verifie()) {
      throw new AccesInterditException(NON_VERIFIE);
    }
    return habilitation.profilId();
  }

  private CompteVersement ouvrir(Acteur artisan, Long profilId) {
    String email =
        transaction.executer(
            () -> utilisateurs.trouverParId(artisan.utilisateurId()).orElseThrow().getEmail());
    String externe =
        prestataire.creerCompteVersement(profilId, email, "compte-versement-v2-" + profilId);
    return transaction.executer(() -> enregistrer(artisan, profilId, externe));
  }

  /** Le double clic qui arrive second trouve le compte deja enregistre par le premier. */
  private CompteVersement enregistrer(Acteur artisan, Long profilId, String externe) {
    Optional<CompteVersement> existant = comptes.trouverParProfilArtisan(profilId);
    if (existant.isPresent()) {
      return existant.get();
    }
    Instant maintenant = Instant.now();
    CompteVersement compte =
        comptes.sauvegarder(CompteVersement.ouvrir(profilId, externe, maintenant));
    journaliser(artisan, ActionAudit.COMPTE_VERSEMENT_CREE, profilId, null, maintenant);
    return compte;
  }

  /** Page de retour : l'etat est relu chez le prestataire. Vide sans compte. */
  public Optional<CompteVersement> actualiser(Long utilisateurId) {
    Optional<CompteVersement> compte = consulter(utilisateurId);
    if (compte.isEmpty() || !prestataire.actif()) {
      return compte;
    }
    EtatCompteVersement etat = prestataire.etatCompte(compte.get().getCompteExterne());
    return Optional.of(appliquer(compte.get().getCompteExterne(), etat));
  }

  /** Etat relu chez le prestataire, hors transaction ; vide pour un compte inconnu. */
  public Optional<EtatCompteVersement> relire(String compteExterne) {
    if (compteExterne == null
        || transaction.executer(() -> comptes.trouverParCompteExterne(compteExterne)).isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(prestataire.etatCompte(compteExterne));
  }

  /** Evenement du prestataire : un compte inconnu est ignore. */
  public void appliquerEtat(String compteExterne, EtatCompteVersement etat) {
    if (compteExterne != null && etat != null) {
      comptes.trouverParCompteExterne(compteExterne).ifPresent(c -> appliquer(compteExterne, etat));
    }
  }

  private CompteVersement appliquer(String compteExterne, EtatCompteVersement etat) {
    return transaction.executer(
        () -> {
          CompteVersement compte = comptes.trouverParCompteExterne(compteExterne).orElseThrow();
          Instant maintenant = Instant.now();
          if (!compte.changerEtat(etat, maintenant)) {
            return compte;
          }
          CompteVersement enregistre = comptes.sauvegarder(compte);
          journaliser(
              Acteur.systeme(),
              ActionAudit.COMPTE_VERSEMENT_MIS_A_JOUR,
              compte.getProfilArtisanId(),
              etat.name(),
              maintenant);
          return enregistre;
        });
  }

  /** Vrai si l'artisan de ce profil peut recevoir des transferts. */
  public boolean estActifPourProfil(Long profilArtisanId) {
    return comptes
        .trouverParProfilArtisan(profilArtisanId)
        .map(CompteVersement::estActif)
        .orElse(false);
  }

  public PageResultat<CompteVersement> lister(EtatCompteVersement etat, PageRequete page) {
    return transaction.executer(() -> comptes.trouver(etat, page));
  }

  private void journaliser(
      Acteur acteur, ActionAudit action, Long profilId, String detail, Instant maintenant) {
    audit.enregistrer(EvenementAudit.nouveau(acteur, action, profilId, detail, maintenant));
  }
}
