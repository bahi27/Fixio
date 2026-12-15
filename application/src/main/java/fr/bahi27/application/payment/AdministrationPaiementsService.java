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
import java.util.Optional;

/** Tableau de bord des paiements et litiges : l'administration libere ou rembourse. */
public class AdministrationPaiementsService {

  private final PaiementMissionRepository paiements;
  private final RemboursementPaiements remboursements;
  private final VersementService versements;
  private final Audit audit;
  private final Transaction transaction;

  public AdministrationPaiementsService(
      PaiementMissionRepository paiements,
      RemboursementPaiements remboursements,
      VersementService versements,
      Audit audit,
      Transaction transaction) {
    this.paiements = paiements;
    this.remboursements = remboursements;
    this.versements = versements;
    this.audit = audit;
    this.transaction = transaction;
  }

  public PageResultat<PaiementMission> lister(FiltrePaiements filtre, PageRequete page) {
    return transaction.executer(() -> paiements.trouver(filtre, page));
  }

  public PaiementMission consulter(Long paiementId) {
    return transaction.executer(() -> trouver(paiementId));
  }

  /**
   * Decision de l'administration, litige compris : les fonds sont liberes et le transfert a
   * l'artisan est prepare dans la meme transaction, puis tente aussitot apres.
   */
  public PaiementMission liberer(Acteur administrateur, Long paiementId) {
    Optional<Long> transfertId =
        transaction.executer(
            () -> {
              PaiementMission paiement = trouver(paiementId);
              Instant maintenant = Instant.now();
              paiement.liberer(maintenant);
              PaiementMission libere = paiements.sauvegarder(paiement);
              journaliser(administrateur, ActionAudit.PAIEMENT_LIBERE, paiementId, maintenant);
              return versements.preparer(libere);
            });
    transfertId.ifPresent(versements::tenter);
    return transaction.executer(() -> trouver(paiementId));
  }

  /**
   * Remboursement integral chez le prestataire. Avant le transfert a l'artisan, il est abandonne ;
   * apres, il faut d'abord annuler le versement (RegleMetierException sinon).
   */
  public PaiementMission rembourser(Acteur administrateur, Long paiementId) {
    PaiementMission paiement =
        transaction.executer(
            () -> {
              PaiementMission trouve = trouver(paiementId);
              if (!trouve.estRemboursable()) {
                throw new RegleMetierException(PaiementMission.NON_PAYE);
              }
              versements.abandonnerAvantRemboursement(administrateur, paiementId);
              return trouve;
            });
    return remboursements.rembourser(paiement, administrateur);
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
