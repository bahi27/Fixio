package fr.bahi27.application.payment;

import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.payment.Paiement;
import fr.bahi27.domain.payment.PaiementEnTrop;
import fr.bahi27.domain.payment.PaiementEnTropRepository;
import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.PaiementMissionRepository;
import fr.bahi27.domain.payment.PaiementRecu;
import fr.bahi27.domain.payment.StatutPaiement;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Paiement reussi chez le prestataire, qu'il arrive par le webhook ou par le retour du client, dans
 * n'importe quel ordre : il ne compte qu'une fois. Un second paiement, ou un montant inattendu, est
 * releve puis rendu au client ; les appels au prestataire se font hors transaction.
 */
public class ConfirmationPaiements {

  private static final System.Logger JOURNAL =
      System.getLogger(ConfirmationPaiements.class.getName());

  private final PaiementMissionRepository paiements;
  private final PaiementEnTropRepository enTrop;
  private final Paiement prestataire;
  private final Transaction transaction;
  private final Audit audit;

  public ConfirmationPaiements(
      PaiementMissionRepository paiements,
      PaiementEnTropRepository enTrop,
      Paiement prestataire,
      Transaction transaction,
      Audit audit) {
    this.paiements = paiements;
    this.enTrop = enTrop;
    this.prestataire = prestataire;
    this.transaction = transaction;
    this.audit = audit;
  }

  /** Applique le paiement, puis rembourse aussitot ce qui est en trop. */
  public void confirmer(PaiementRecu recu) {
    transaction
        .executer(() -> appliquer(recu, Instant.now()))
        .ifPresent(this::rembourserSansEchouer);
  }

  /**
   * A appeler dans une transaction. Rend le paiement en trop a rembourser, s'il y en a un nouveau.
   * Le meme paiement recu deux fois (webhook et retour) ne change plus rien.
   */
  Optional<Long> appliquer(PaiementRecu recu, Instant maintenant) {
    Optional<PaiementMission> trouve = paiements.trouverParId(recu.paiementId());
    if (trouve.isEmpty() || dejaPrisEnCompte(trouve.get(), recu)) {
      return Optional.empty();
    }
    PaiementMission paiement = trouve.get();
    if (!recu.estConformeA(paiement.getMontantCentimes())) {
      return Optional.of(relever(paiement, recu, PaiementEnTrop.Motif.MONTANT_INATTENDU));
    }
    if (paiement.getStatut() != StatutPaiement.EN_ATTENTE) {
      return Optional.of(relever(paiement, recu, PaiementEnTrop.Motif.SECOND_PAIEMENT));
    }
    paiement.confirmerPaye(recu.paiementExterne(), maintenant);
    paiements.sauvegarder(paiement);
    journaliser(Acteur.systeme(), ActionAudit.PAIEMENT_RECU, paiement.getId(), null, maintenant);
    return Optional.empty();
  }

  private boolean dejaPrisEnCompte(PaiementMission paiement, PaiementRecu recu) {
    return Objects.equals(paiement.getPaiementExterne(), recu.paiementExterne())
        || enTrop.trouverParPaiementExterne(recu.paiementExterne()).isPresent();
  }

  private Long relever(PaiementMission paiement, PaiementRecu recu, PaiementEnTrop.Motif motif) {
    Instant maintenant = Instant.now();
    PaiementEnTrop releve =
        enTrop.sauvegarder(PaiementEnTrop.relever(paiement.getId(), recu, motif, maintenant));
    journaliser(
        Acteur.systeme(),
        ActionAudit.PAIEMENT_EN_TROP_RECU,
        paiement.getId(),
        motif.name(),
        maintenant);
    return releve.getId();
  }

  /** Apres un echec, le paiement en trop reste a rembourser : l'administration relance. */
  void rembourserSansEchouer(Long enTropId) {
    try {
      rembourser(Acteur.systeme(), enTropId);
    } catch (RuntimeException echec) {
      JOURNAL.log(
          System.Logger.Level.WARNING,
          "Remboursement du paiement en trop {0} a relancer : {1}",
          enTropId,
          echec.getClass().getSimpleName());
    }
  }

  /** Leve PrestataireIndisponibleException si le prestataire refuse : l'essai est compte. */
  public PaiementEnTrop rembourser(Acteur acteur, Long enTropId) {
    Essai essai = transaction.executer(() -> nouvelEssai(enTropId));
    prestataire.rembourser(essai.paiementExterne(), essai.montantCentimes(), essai.cle());
    return transaction.executer(() -> constaterRembourse(acteur, enTropId));
  }

  /** Ce qu'il faut envoyer au prestataire pour un essai de remboursement. */
  private record Essai(String paiementExterne, long montantCentimes, String cle) {}

  private Essai nouvelEssai(Long enTropId) {
    PaiementEnTrop trouve = trouver(enTropId);
    String cle = trouve.nouvelleTentative();
    enTrop.sauvegarder(trouve);
    return new Essai(trouve.getPaiementExterne(), trouve.getMontantCentimes(), cle);
  }

  private PaiementEnTrop constaterRembourse(Acteur acteur, Long enTropId) {
    PaiementEnTrop trouve = trouver(enTropId);
    Instant maintenant = Instant.now();
    trouve.constaterRembourse(maintenant);
    PaiementEnTrop rembourse = enTrop.sauvegarder(trouve);
    journaliser(
        acteur,
        ActionAudit.PAIEMENT_EN_TROP_REMBOURSE,
        trouve.getPaiementId(),
        trouve.getMotif().name(),
        maintenant);
    return rembourse;
  }

  public PageResultat<PaiementEnTrop> lister(PageRequete page) {
    return transaction.executer(() -> enTrop.trouver(page));
  }

  private PaiementEnTrop trouver(Long enTropId) {
    return enTrop
        .trouverParId(enTropId)
        .orElseThrow(() -> new RessourceIntrouvableException("Paiement en trop introuvable"));
  }

  private void journaliser(
      Acteur acteur, ActionAudit action, Long paiementId, String detail, Instant maintenant) {
    audit.enregistrer(EvenementAudit.nouveau(acteur, action, paiementId, detail, maintenant));
  }
}
