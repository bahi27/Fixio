package fr.bahi27.application.payment;

import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.payment.Paiement;
import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.PaiementMissionRepository;
import java.time.Instant;

/**
 * Remboursement integral d'un paiement recu : appel au prestataire hors transaction, puis statut
 * REMBOURSE. La cle d'idempotence empeche un double remboursement si l'appel est rejoue.
 */
public class RemboursementPaiements {

  private static final System.Logger JOURNAL =
      System.getLogger(RemboursementPaiements.class.getName());

  private final PaiementMissionRepository paiements;
  private final Paiement prestataire;
  private final Transaction transaction;
  private final Audit audit;

  public RemboursementPaiements(
      PaiementMissionRepository paiements,
      Paiement prestataire,
      Transaction transaction,
      Audit audit) {
    this.paiements = paiements;
    this.prestataire = prestataire;
    this.transaction = transaction;
    this.audit = audit;
  }

  /** Apres une annulation : un echec laisse le paiement PAYE, l'administration relance. */
  public void apresAnnulation(Long missionId) {
    if (!prestataire.actif()) {
      return;
    }
    paiements
        .trouverParMission(missionId)
        .filter(PaiementMission::estPaye)
        .ifPresent(this::rembourserSansEchouer);
  }

  private void rembourserSansEchouer(PaiementMission paiement) {
    try {
      rembourser(paiement, Acteur.systeme());
    } catch (RuntimeException echec) {
      JOURNAL.log(
          System.Logger.Level.WARNING,
          "Remboursement du paiement {0} a relancer : {1}",
          paiement.getId(),
          echec.getClass().getSimpleName());
    }
  }

  /**
   * Leve PrestataireIndisponibleException si le prestataire refuse : rien ne change alors. Un
   * transfert a l'artisan qui n'est pas parti doit avoir ete abandonne avant.
   */
  PaiementMission rembourser(PaiementMission paiement, Acteur acteur) {
    prestataire.rembourser(
        paiement.getPaiementExterne(),
        paiement.getMontantCentimes(),
        "remboursement-" + paiement.getId());
    return transaction.executer(
        () -> {
          PaiementMission relu = paiements.trouverParId(paiement.getId()).orElseThrow();
          Instant maintenant = Instant.now();
          relu.rembourser(maintenant);
          PaiementMission rembourse = paiements.sauvegarder(relu);
          audit.enregistrer(
              EvenementAudit.nouveau(
                  acteur, ActionAudit.PAIEMENT_REMBOURSE, relu.getId(), null, maintenant));
          return rembourse;
        });
  }
}
