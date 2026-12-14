package fr.bahi27.app.planification;

import fr.bahi27.application.catalog.DocumentVerificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Supprime les documents de verification dont le delai de conservation est passe. */
@Component
public class PurgeDocumentsPlanifiee {

  private static final Logger JOURNAL = LoggerFactory.getLogger(PurgeDocumentsPlanifiee.class);

  private final DocumentVerificationService documentService;

  public PurgeDocumentsPlanifiee(DocumentVerificationService documentService) {
    this.documentService = documentService;
  }

  @Scheduled(fixedDelayString = "${bahi27.verification.documents.purge-delai-ms:3600000}")
  public void purger() {
    int supprimes = documentService.purgerLesDocumentsEchus();
    JOURNAL.info("Purge des documents de verification : {} document(s) supprime(s)", supprimes);
  }
}
