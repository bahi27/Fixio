package fr.bahi27.application.review;

import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.review.Avis;
import fr.bahi27.domain.review.AvisRepository;
import java.time.Instant;

/** ADMIN : liste de tous les avis et masquage, journalise ; la note de l'artisan suit. */
public class ModerationAvisService {

  private final AvisRepository avisRepository;
  private final AvisService avisService;
  private final Audit audit;
  private final Transaction transaction;

  public ModerationAvisService(
      AvisRepository avisRepository,
      AvisService avisService,
      Audit audit,
      Transaction transaction) {
    this.avisRepository = avisRepository;
    this.avisService = avisService;
    this.audit = audit;
    this.transaction = transaction;
  }

  public PageResultat<Avis> lister(PageRequete page) {
    return transaction.executer(() -> avisRepository.trouverTous(page));
  }

  /** Masquer un avis deja masque ne change rien et ne journalise pas une seconde fois. */
  public Avis masquer(Acteur administrateur, Long avisId) {
    return transaction.executer(
        () -> {
          Avis avis =
              avisRepository
                  .trouverParId(avisId)
                  .orElseThrow(() -> new RessourceIntrouvableException("Avis introuvable"));
          return avis.estVisible() ? masquerVisible(administrateur, avis) : avis;
        });
  }

  private Avis masquerVisible(Acteur administrateur, Avis avis) {
    Instant maintenant = Instant.now();
    avis.masquer(maintenant);
    Avis masque = avisRepository.sauvegarder(avis);
    avisService.recalculerNotes(avis.getProfilArtisanId(), maintenant);
    audit.enregistrer(
        EvenementAudit.nouveau(
            administrateur, ActionAudit.AVIS_MASQUE, avis.getId(), null, maintenant));
    return masque;
  }
}
