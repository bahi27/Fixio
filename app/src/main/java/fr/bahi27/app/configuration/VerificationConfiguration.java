package fr.bahi27.app.configuration;

import fr.bahi27.application.catalog.DocumentVerificationService;
import fr.bahi27.application.catalog.VerificationArtisanService;
import fr.bahi27.domain.catalog.DocumentVerificationRepository;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.common.Antivirus;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.storage.request.LocalFileStorage;
import java.nio.file.Path;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Verification des artisans. Les documents ont leur propre stockage, prive : il n'est pas un bean,
 * donc aucun autre service ne peut le recevoir par erreur.
 */
@Configuration
public class VerificationConfiguration {

  @Bean
  public DocumentVerificationService documentVerificationService(
      ProfilArtisanRepository profilRepository,
      DocumentVerificationRepository documentRepository,
      Audit audit,
      Transaction transaction,
      Antivirus antivirus,
      @Value("${bahi27.verification.documents.dossier}") String dossier) {
    return new DocumentVerificationService(
        profilRepository,
        documentRepository,
        new LocalFileStorage(Path.of(dossier)),
        audit,
        transaction,
        antivirus);
  }

  @Bean
  public VerificationArtisanService verificationArtisanService(
      ProfilArtisanRepository profilRepository,
      DocumentVerificationRepository documentRepository,
      Audit audit,
      Transaction transaction,
      @Value("${bahi27.verification.documents.conservation}") Duration conservation) {
    return new VerificationArtisanService(
        profilRepository, documentRepository, audit, transaction, conservation);
  }
}
