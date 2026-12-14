package fr.bahi27.application.request;

import fr.bahi27.domain.request.FileStorage;
import java.time.Duration;
import java.time.Instant;
import java.util.function.Predicate;

/**
 * Supprime les fichiers du stockage qu'aucune ligne ne reference : ecrits puis abandonnes par une
 * transaction annulee, ou restes apres une suppression interrompue. Un fichier plus recent que le
 * delai de grace est laisse : son envoi peut etre en cours.
 */
public class NettoyageFichiersOrphelinsService {

  /** Un passage examine au plus ce nombre de fichiers ; le suivant prend la suite. */
  public static final int TAILLE_LOT = 1000;

  private final FileStorage stockage;
  private final Predicate<String> referencee;
  private final Duration grace;

  public NettoyageFichiersOrphelinsService(
      FileStorage stockage, Predicate<String> referencee, Duration grace) {
    this.stockage = stockage;
    this.referencee = referencee;
    this.grace = grace;
  }

  /** Rend le nombre de fichiers supprimes. */
  public int supprimerLesOrphelins() {
    Instant limite = Instant.now().minus(grace);
    int supprimes = 0;
    for (String cle : stockage.clesAnterieuresA(limite, TAILLE_LOT)) {
      if (!referencee.test(cle)) {
        stockage.supprimer(cle);
        supprimes++;
      }
    }
    return supprimes;
  }
}
