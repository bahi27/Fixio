package fr.bahi27.app.planification;

import fr.bahi27.application.request.NettoyageFichiersOrphelinsService;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Supprime chaque jour les fichiers orphelins : photos des demandes, documents des artisans et
 * photos de profil.
 */
@Component
public class NettoyageFichiersPlanifie {

  private static final Logger JOURNAL = LoggerFactory.getLogger(NettoyageFichiersPlanifie.class);

  private static final String NOM = "nettoyage-fichiers-orphelins";

  /** Un peu moins que la periode par defaut : une seule instance travaille par periode. */
  private static final Duration BAIL = Duration.ofHours(23);

  private final NettoyageFichiersOrphelinsService photos;
  private final NettoyageFichiersOrphelinsService documents;
  private final NettoyageFichiersOrphelinsService photosProfil;
  private final ExecutionUnique executionUnique;

  public NettoyageFichiersPlanifie(
      @Qualifier("nettoyagePhotos") NettoyageFichiersOrphelinsService photos,
      @Qualifier("nettoyageDocuments") NettoyageFichiersOrphelinsService documents,
      @Qualifier("nettoyagePhotosProfil") NettoyageFichiersOrphelinsService photosProfil,
      ExecutionUnique executionUnique) {
    this.photos = photos;
    this.documents = documents;
    this.photosProfil = photosProfil;
    this.executionUnique = executionUnique;
  }

  /** Declenchement planifie : seulement sur l'instance qui obtient le bail. */
  @Scheduled(fixedDelayString = "${bahi27.stockage.nettoyage-delai-ms:86400000}")
  public void declencher() {
    executionUnique.executer(NOM, BAIL, this::nettoyer);
  }

  public void nettoyer() {
    int supprimes =
        photos.supprimerLesOrphelins()
            + documents.supprimerLesOrphelins()
            + photosProfil.supprimerLesOrphelins();
    JOURNAL.info("Nettoyage des fichiers orphelins : {} fichier(s) supprime(s)", supprimes);
  }
}
