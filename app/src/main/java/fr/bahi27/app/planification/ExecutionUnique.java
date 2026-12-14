package fr.bahi27.app.planification;

import fr.bahi27.persistence.planification.VerrouTaches;
import java.time.Duration;
import java.util.function.BiPredicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Une tache planifiee ne s'execute que sur l'instance qui obtient son bail en base : a plusieurs
 * instances, une seule travaille par periode. Le bail est un peu plus court que la periode.
 */
@Component
public class ExecutionUnique {

  private static final Logger JOURNAL = LoggerFactory.getLogger(ExecutionUnique.class);

  private final BiPredicate<String, Duration> prendreBail;

  @Autowired
  public ExecutionUnique(VerrouTaches verrou) {
    this(verrou::prendre);
  }

  ExecutionUnique(BiPredicate<String, Duration> prendreBail) {
    this.prendreBail = prendreBail;
  }

  /** Rend vrai si la tache a ete executee ici. */
  public boolean executer(String nom, Duration bail, Runnable tache) {
    if (!prendreBail.test(nom, bail)) {
      JOURNAL.debug("Tache {} deja prise par une autre instance", nom);
      return false;
    }
    tache.run();
    return true;
  }
}
