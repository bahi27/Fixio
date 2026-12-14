package fr.bahi27.application.payment;

import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.payment.FiltrePaiements;
import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.PaiementMissionRepository;
import java.time.Instant;

/** Tableau de bord des paiements et litiges : l'administration libere ou rembourse. */
public class AdministrationPaiementsService {

  private final PaiementMissionRepository paiements;
  private final RemboursementPaiements remboursements;
  private final Audit audit;
  private final Transaction transaction;

  public AdministrationPaiementsService(
      PaiementMissionRepository paiements,
      RemboursementPaiements remboursements,
      Audit audit,
      Transaction transaction) {
    this.paiements = paiements;
    this.remboursements = remboursements;
    this.audit = audit;
    this.transaction = transaction;
  }

  public PageResultat<PaiementMission> lister(FiltrePaiements filtre, PageRequete page) {
    return transaction.executer(() -> paiements.trouver(filtre, page));
  }

  /** Decision de l'administration, litige compris : l'argent est du a l'artisan. */
  public PaiementMission liberer(Acteur administrateur, Long paiementId) {
    return transaction.executer(
        () -> {
          PaiementMission paiement = trouver(paiementId);
          Instant maintenant = Instant.now();
          paiement.liberer(maintenant);
          PaiementMission libere = paiements.sauvegarder(paiement);
          journaliser(administrateur, ActionAudit.PAIEMENT_LIBERE, paiementId, maintenant);
          return libere;
        });
  }

  /** Remboursement integral chez le prestataire, puis journal. */
  public PaiementMission rembourser(Acteur administrateur, Long paiementId) {
    PaiementMission paiement = transaction.executer(() -> trouver(paiementId));
    if (!paiement.estPaye()) {
      throw new RegleMetierException(PaiementMission.NON_PAYE);
    }
    PaiementMission rembourse = remboursements.rembourser(paiement);
    transaction.executer(
        () -> {
          journaliser(administrateur, ActionAudit.PAIEMENT_REMBOURSE, paiementId, Instant.now());
          return null;
        });
    return rembourse;
  }

  private PaiementMission trouver(Long paiementId) {
    return paiements
        .trouverParId(paiementId)
        .orElseThrow(() -> new RessourceIntrouvableException("Paiement introuvable"));
  }

  private void journaliser(Acteur acteur, ActionAudit action, Long cibleId, Instant maintenant) {
    audit.enregistrer(EvenementAudit.nouveau(acteur, action, cibleId, null, maintenant));
  }
}
