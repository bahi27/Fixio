package fr.bahi27.app.planification;

import fr.bahi27.application.catalog.DocumentVerificationService;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Supprime les documents de verification dont le delai de conservation est passe. */
@Component
public class PurgeDocumentsPlanifiee {

  private static final Logger JOURNAL = LoggerFactory.getLogger(PurgeDocumentsPlanifiee.class);

  private static final String NOM = "purge-documents";

  /** Un peu moins que la periode par defaut : une seule instance travaille par periode. */
  private static final Duration BAIL = Duration.ofMinutes(55);

  private final DocumentVerificationService documentService;
  private final ExecutionUnique executionUnique;

  public PurgeDocumentsPlanifiee(
      DocumentVerificationService documentService, ExecutionUnique executionUnique) {
    this.documentService = documentService;
    this.executionUnique = executionUnique;
  }

  /** Declenchement planifie : seulement sur l'instance qui obtient le bail. */
  @Scheduled(fixedDelayString = "${bahi27.verification.documents.purge-delai-ms:3600000}")
  public void declencher() {
    executionUnique.executer(NOM, BAIL, this::purger);
  }

  public void purger() {
    int supprimes = documentService.purgerLesDocumentsEchus();
    JOURNAL.info("Purge des documents de verification : {} document(s) supprime(s)", supprimes);
  }
}
