package fr.bahi27.application.payment;

import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.payment.Commission;
import fr.bahi27.domain.payment.CompteVersement;
import fr.bahi27.domain.payment.CompteVersementRepository;
import fr.bahi27.domain.payment.DemandeTransfert;
import fr.bahi27.domain.payment.Paiement;
import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.PaiementMissionRepository;
import fr.bahi27.domain.payment.StatutTransfert;
import fr.bahi27.domain.payment.TransfertArtisan;
import fr.bahi27.domain.payment.TransfertArtisanRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Versement a l'artisan des fonds liberes, moins la commission. Le transfert est prepare dans la
 * transaction de la liberation, puis tente hors transaction : reserve (EN_COURS), appel au
 * prestataire avec une cle d'idempotence stable, resultat enregistre. Un echec est repris par la
 * tache planifiee.
 */
public class VersementService {

  /** Au-dela, seule l'administration relance : le compteur repart alors de zero. */
  public static final int TENTATIVES_MAX = 20;

  /** Une reservation plus ancienne vient d'une instance arretee pendant l'appel. */
  public static final Duration RESERVATION_PERIMEE = Duration.ofMinutes(10);

  static final int LOT = 100;
  static final String INTROUVABLE = "Versement introuvable";

  private static final System.Logger JOURNAL = System.getLogger(VersementService.class.getName());

  private final TransfertArtisanRepository transferts;
  private final CompteVersementRepository comptes;
  private final PaiementMissionRepository paiements;
  private final Paiement prestataire;
  private final Commission commission;
  private final Audit audit;
  private final Transaction transaction;

  /** Ou lire et ecrire : transferts, comptes des artisans et paiements des clients. */
  public record Depots(
      TransfertArtisanRepository transferts,
      CompteVersementRepository comptes,
      PaiementMissionRepository paiements) {}

  public VersementService(
      Depots depots,
      Paiement prestataire,
      Commission commission,
      Audit audit,
      Transaction transaction) {
    this.transferts = depots.transferts();
    this.comptes = depots.comptes();
    this.paiements = depots.paiements();
    this.prestataire = prestataire;
    this.commission = commission;
    this.audit = audit;
    this.transaction = transaction;
  }

  /**
   * Appele dans la transaction de la liberation : le transfert est cree avec elle, ou pas du tout.
   * Vide sans prestataire actif.
   */
  public Optional<Long> preparer(PaiementMission libere) {
    if (!prestataire.actif()) {
      return Optional.empty();
    }
    Instant maintenant = Instant.now();
    TransfertArtisan transfert =
        transferts.sauvegarder(TransfertArtisan.preparer(libere, commission, maintenant));
    journaliser(Acteur.systeme(), ActionAudit.VERSEMENT_PREVU, transfert, maintenant);
    return Optional.of(transfert.getId());
  }

  /**
   * Tente le transfert ; un echec est enregistre pour la reprise, jamais propage. Un litige ouvert
   * depuis la liberation retient les fonds jusqu'a la decision de l'administration.
   */
  public void tenter(Long transfertId) {
    tenter(transfertId, false);
  }

  private void tenter(Long transfertId, boolean malgreLitige) {
    Optional<DemandeTransfert> demande;
    try {
      demande = transaction.executer(() -> reserver(transfertId, malgreLitige));
    } catch (ConflitDeConcurrenceException | RegleMetierException dejaPris) {
      return;
    }
    demande.ifPresent(this::appeler);
  }

  private Optional<DemandeTransfert> reserver(Long transfertId, boolean malgreLitige) {
    TransfertArtisan transfert = transferts.trouverParId(transfertId).orElseThrow();
    PaiementMission paiement = paiements.trouverParId(transfert.getPaiementId()).orElseThrow();
    boolean retenu = paiement.estContesteDepuisLaLiberation() && !malgreLitige;
    if (!transfert.estOuvert() || !paiement.estLibere() || retenu) {
      return Optional.empty();
    }
    Optional<CompteVersement> compte =
        comptes
            .trouverParProfilArtisan(transfert.getProfilArtisanId())
            .filter(CompteVersement::estActif);
    if (compte.isEmpty()) {
      transfert.attendreCompte();
      transferts.sauvegarder(transfert);
      return Optional.empty();
    }
    transfert.reserver(Instant.now());
    return Optional.of(demande(transferts.sauvegarder(transfert), compte.get(), paiement));
  }

  private static DemandeTransfert demande(
      TransfertArtisan reserve, CompteVersement compte, PaiementMission paiement) {
    return new DemandeTransfert(
        reserve.getId(),
        reserve.getMissionId(),
        compte.getCompteExterne(),
        paiement.getPaiementExterne(),
        reserve.getMontantNetCentimes());
  }

  private void appeler(DemandeTransfert demande) {
    Long id = demande.transfertId();
    String externe;
    try {
      externe = prestataire.transferer(demande, cleTransfert(id));
    } catch (RuntimeException echec) {
      String motif = echec.getClass().getSimpleName();
      JOURNAL.log(System.Logger.Level.WARNING, "Versement {0} a relancer : {1}", id, motif);
      enregistrer(id, t -> t.echouer(motif, Instant.now()), ActionAudit.VERSEMENT_ECHOUE);
      return;
    }
    enregistrer(id, t -> t.reussir(externe, Instant.now()), ActionAudit.VERSEMENT_EFFECTUE);
  }

  private void enregistrer(
      Long transfertId, Consumer<TransfertArtisan> changement, ActionAudit action) {
    transaction.executer(
        () -> {
          TransfertArtisan transfert = transferts.trouverParId(transfertId).orElseThrow();
          changement.accept(transfert);
          TransfertArtisan enregistre = transferts.sauvegarder(transfert);
          journaliser(Acteur.systeme(), action, enregistre, Instant.now());
          return null;
        });
  }

  /** Tache planifiee : echecs, comptes devenus actifs, reservations perimees. */
  public int reprendre() {
    Instant perimee = Instant.now().minus(RESERVATION_PERIMEE);
    List<Long> ids =
        transaction.executer(() -> transferts.trouverIdsAReprendre(TENTATIVES_MAX, perimee, LOT));
    ids.forEach(this::tenter);
    return ids.size();
  }

  /** Administration : relance tout de suite, malgre le plafond de tentatives ou un litige. */
  public TransfertArtisan relancer(Acteur administrateur, Long transfertId) {
    transaction.executer(
        () -> {
          TransfertArtisan transfert = trouver(transfertId);
          transfert.autoriserRelance();
          TransfertArtisan enregistre = transferts.sauvegarder(transfert);
          journaliser(administrateur, ActionAudit.VERSEMENT_RELANCE, enregistre, Instant.now());
          return enregistre;
        });
    tenter(transfertId, true);
    return transaction.executer(() -> trouver(transfertId));
  }

  /**
   * Administration : reprend chez le prestataire un transfert deja fait (litige, erreur). Refuse
   * par le prestataire si l'artisan a deja retire les fonds : l'administration traite alors a la
   * main.
   */
  public TransfertArtisan annuler(Acteur administrateur, Long transfertId) {
    TransfertArtisan transfert = transaction.executer(() -> trouver(transfertId));
    transfert.exigerEffectue();
    prestataire.annulerTransfert(
        transfert.getTransfertExterne(),
        transfert.getMontantNetCentimes(),
        "annulation-transfert-" + transfertId);
    return transaction.executer(
        () -> {
          TransfertArtisan relu = trouver(transfertId);
          relu.constaterAnnule(Instant.now());
          TransfertArtisan enregistre = transferts.sauvegarder(relu);
          journaliser(administrateur, ActionAudit.VERSEMENT_ANNULE, enregistre, Instant.now());
          return enregistre;
        });
  }

  /**
   * Dans la transaction d'un remboursement : le transfert qui n'est pas parti est abandonne ; un
   * transfert en cours ou fait bloque le remboursement (RegleMetierException).
   */
  public void abandonnerAvantRemboursement(Acteur acteur, Long paiementId) {
    transferts
        .trouverParPaiement(paiementId)
        .filter(transfert -> transfert.getStatut() != StatutTransfert.ANNULE)
        .ifPresent(
            transfert -> {
              Instant maintenant = Instant.now();
              transfert.abandonner(maintenant);
              TransfertArtisan enregistre = transferts.sauvegarder(transfert);
              journaliser(acteur, ActionAudit.VERSEMENT_ANNULE, enregistre, maintenant);
            });
  }

  /**
   * Remboursement constate chez le prestataire : abandonne le transfert qui n'est pas parti. Un
   * transfert en cours ou fait reste tel quel, pour l'administration : l'evenement ne doit pas
   * echouer, sinon le prestataire le renverrait sans fin.
   */
  public void abandonnerSiPossible(Long paiementId) {
    transferts
        .trouverParPaiement(paiementId)
        .filter(t -> t.estOuvert() && t.getStatut() != StatutTransfert.EN_COURS)
        .ifPresent(
            transfert -> {
              transfert.abandonner(Instant.now());
              journaliser(
                  Acteur.systeme(),
                  ActionAudit.VERSEMENT_ANNULE,
                  transferts.sauvegarder(transfert),
                  Instant.now());
            });
  }

  /** Evenement du prestataire : transfert cree, retrouve par sa reference ou par la notre. */
  public void constaterCree(String transfertExterne, Long transfertId) {
    retrouver(transfertExterne, transfertId)
        .filter(TransfertArtisan::estOuvert)
        .ifPresent(
            transfert -> {
              transfert.reussir(transfertExterne, Instant.now());
              journaliser(
                  Acteur.systeme(),
                  ActionAudit.VERSEMENT_EFFECTUE,
                  transferts.sauvegarder(transfert),
                  Instant.now());
            });
  }

  /** Evenement du prestataire : transfert annule (depuis son tableau de bord, par exemple). */
  public void constaterAnnule(String transfertExterne, Long transfertId) {
    retrouver(transfertExterne, transfertId)
        .filter(transfert -> transfert.getStatut() == StatutTransfert.EFFECTUE)
        .ifPresent(
            transfert -> {
              transfert.constaterAnnule(Instant.now());
              journaliser(
                  Acteur.systeme(),
                  ActionAudit.VERSEMENT_ANNULE,
                  transferts.sauvegarder(transfert),
                  Instant.now());
            });
  }

  private Optional<TransfertArtisan> retrouver(String transfertExterne, Long transfertId) {
    Optional<TransfertArtisan> parExterne =
        transfertExterne == null
            ? Optional.empty()
            : transferts.trouverParTransfertExterne(transfertExterne);
    if (parExterne.isPresent() || transfertId == null) {
      return parExterne;
    }
    return transferts.trouverParId(transfertId);
  }

  public Optional<TransfertArtisan> duPaiement(Long paiementId) {
    return transferts.trouverParPaiement(paiementId);
  }

  public PageResultat<TransfertArtisan> listerPourArtisan(Long profilId, PageRequete page) {
    if (profilId == null) {
      return new PageResultat<>(List.of(), 0);
    }
    return transaction.executer(() -> transferts.trouverParArtisan(profilId, page));
  }

  public PageResultat<TransfertArtisan> lister(StatutTransfert statut, PageRequete page) {
    return transaction.executer(() -> transferts.trouver(statut, page));
  }

  private TransfertArtisan trouver(Long transfertId) {
    return transferts
        .trouverParId(transfertId)
        .orElseThrow(() -> new RessourceIntrouvableException(INTROUVABLE));
  }

  static String cleTransfert(Long transfertId) {
    return "transfert-" + transfertId;
  }

  /** Montants seulement : ni identifiant du prestataire ni donnee de l'artisan. */
  private void journaliser(
      Acteur acteur, ActionAudit action, TransfertArtisan transfert, Instant maintenant) {
    String detail =
        "net "
            + transfert.getMontantNetCentimes()
            + " centimes, commission "
            + transfert.getCommissionCentimes()
            + " centimes";
    audit.enregistrer(
        EvenementAudit.nouveau(acteur, action, transfert.getId(), detail, maintenant));
  }
}
