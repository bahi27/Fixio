package fr.bahi27.application.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class ConservationAdressesIpServiceTest {

  private static final Instant MAINTENANT = Instant.parse("2026-12-14T10:00:00Z");
  private static final Clock HORLOGE = Clock.fixed(MAINTENANT, ZoneOffset.UTC);

  @Test
  void la_limite_est_maintenant_moins_la_duree_de_conservation() {
    LimiteNotee audit = new LimiteNotee();

    int oubliees =
        new ConservationAdressesIpService(audit, Duration.ofDays(90), HORLOGE).appliquer();

    assertEquals(3, oubliees);
    assertEquals(MAINTENANT.minus(Duration.ofDays(90)), audit.limite);
  }

  @Test
  void une_duree_nulle_ou_negative_est_refusee() {
    FakeAudit audit = new FakeAudit();
    assertThrows(
        RegleMetierException.class,
        () -> new ConservationAdressesIpService(audit, Duration.ZERO, HORLOGE));
    assertThrows(
        RegleMetierException.class,
        () -> new ConservationAdressesIpService(audit, Duration.ofDays(-1), HORLOGE));
    assertThrows(
        RegleMetierException.class, () -> new ConservationAdressesIpService(audit, null, HORLOGE));
  }

  private static final class LimiteNotee extends FakeAudit {
    private Instant limite;

    @Override
    public int oublierAdressesIp(Instant limite) {
      this.limite = limite;
      return 3;
    }
  }
}
