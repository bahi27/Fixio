package fr.bahi27.application.request;

import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.DemandeRepository;
import fr.bahi27.domain.request.FiltreDemandes;
import fr.bahi27.domain.request.FiltreOffres;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.OffreRepository;
import java.time.Instant;
import java.util.function.Consumer;

/** ADMIN : listes des demandes et des offres, masquage d'une demande publiee, journalise. */
public class ModerationDemandeService {

  private final DemandeRepository demandeRepository;
  private final OffreRepository offreRepository;
  private final Audit audit;
  private final Transaction transaction;

  public ModerationDemandeService(
      DemandeRepository demandeRepository,
      OffreRepository offreRepository,
      Audit audit,
      Transaction transaction) {
    this.demandeRepository = demandeRepository;
    this.offreRepository = offreRepository;
    this.audit = audit;
    this.transaction = transaction;
  }

  public PageResultat<Demande> listerDemandes(FiltreDemandes filtre, PageRequete page) {
    FiltreDemandes effectif = filtre == null ? FiltreDemandes.aucun() : filtre;
    return transaction.executer(() -> demandeRepository.rechercher(effectif, page));
  }

  public PageResultat<Offre> listerOffres(FiltreOffres filtre, PageRequete page) {
    FiltreOffres effectif = filtre == null ? FiltreOffres.aucun() : filtre;
    return transaction.executer(() -> offreRepository.rechercher(effectif, page));
  }

  /** Le motif, facultatif, ne va qu'au journal d'audit. */
  public Demande masquer(Acteur administrateur, Long demandeId, String motif) {
    return modifier(
        administrateur,
        demandeId,
        ActionAudit.DEMANDE_MASQUEE,
        motif,
        demande -> demande.masquer(Instant.now()));
  }

  public Demande demasquer(Acteur administrateur, Long demandeId) {
    return modifier(
        administrateur,
        demandeId,
        ActionAudit.DEMANDE_DEMASQUEE,
        null,
        demande -> demande.demasquer(Instant.now()));
  }

  private Demande modifier(
      Acteur acteur, Long demandeId, ActionAudit action, String motif, Consumer<Demande> effet) {
    return transaction.executer(
        () -> {
          Demande demande =
              demandeRepository
                  .trouverParId(demandeId)
                  .orElseThrow(() -> new RessourceIntrouvableException("Demande introuvable"));
          effet.accept(demande);
          Demande enregistree = demandeRepository.sauvegarder(demande);
          audit.enregistrer(
              EvenementAudit.avecMotif(acteur, action, demandeId, motif, Instant.now()));
          return enregistree;
        });
  }
}
