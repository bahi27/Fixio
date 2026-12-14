package fr.bahi27.application.audit;

import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.RegleMetierException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/** Applique la duree de conservation des adresses IP du journal d'audit (90 jours par defaut). */
public class ConservationAdressesIpService {

  private final Audit audit;
  private final Duration conservation;
  private final Clock horloge;

  public ConservationAdressesIpService(Audit audit, Duration conservation, Clock horloge) {
    if (conservation == null || conservation.isNegative() || conservation.isZero()) {
      throw new RegleMetierException("La duree de conservation des adresses IP doit etre positive");
    }
    this.audit = audit;
    this.conservation = conservation;
    this.horloge = horloge;
  }

  /** Rend le nombre d'evenements dont l'adresse IP vient d'etre oubliee. */
  public int appliquer() {
    Instant limite = Instant.now(horloge).minus(conservation);
    return audit.oublierAdressesIp(limite);
  }
}
