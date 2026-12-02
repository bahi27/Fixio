package fr.bahi27.application.request;

import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RessourceIntrouvableException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Le cas normal est couvert par les services des missions. */
class AttributionServiceTest {

  private final AttributionService service =
      new AttributionService(new FakeDemandeRepository(), new FakeOffreRepository());

  @Test
  void une_offre_ou_une_demande_absente_est_introuvable() {
    assertThrows(RessourceIntrouvableException.class, () -> service.consulter(1L));
    assertThrows(
        RessourceIntrouvableException.class, () -> service.terminerDemande(1L, Instant.now()));
    assertThrows(
        RessourceIntrouvableException.class, () -> service.annulerDemande(1L, Instant.now()));
  }
}
