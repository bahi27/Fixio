package fr.bahi27.application.request;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class NettoyageFichiersOrphelinsServiceTest {

  private final FakeFileStorage stockage = new FakeFileStorage();

  @Test
  void seuls_les_fichiers_sans_ligne_sont_supprimes() {
    ecrire("connu");
    ecrire("orphelin-1");
    ecrire("orphelin-2");
    NettoyageFichiersOrphelinsService service =
        new NettoyageFichiersOrphelinsService(
            stockage, Set.of("connu")::contains, Duration.ofHours(24));

    assertEquals(2, service.supprimerLesOrphelins());

    assertEquals(1, stockage.nombreFichiers());
    assertEquals(List.of("connu"), stockage.clesAnterieuresA(Instant.now(), 10));
    assertEquals(0, service.supprimerLesOrphelins());
  }

  private void ecrire(String cle) {
    stockage.sauvegarder(cle, new ByteArrayInputStream(new byte[] {1}), "image/png");
  }
}
