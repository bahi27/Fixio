package fr.bahi27.domain.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import org.junit.jupiter.api.Test;

class LieuDemandeTest {

  @Test
  void leLieuEstNettoye() {
    LieuDemande lieu = new LieuDemande(1L, " 75011 ", "  Paris ");

    assertEquals("75011", lieu.codePostal());
    assertEquals("Paris", lieu.ville());
  }

  @Test
  void lAdresseLaVilleEtLeCodePostalSontObligatoires() {
    assertThrows(RegleMetierException.class, () -> new LieuDemande(null, "75011", "Paris"));
    assertThrows(RegleMetierException.class, () -> new LieuDemande(1L, " ", "Paris"));
    assertThrows(RegleMetierException.class, () -> new LieuDemande(1L, "75011", null));
  }

  @Test
  void lesLongueursSontBornees() {
    String codeTropLong = "1".repeat(LieuDemande.LONGUEUR_MAX_CODE_POSTAL + 1);
    String villeTropLongue = "a".repeat(LieuDemande.LONGUEUR_MAX_VILLE + 1);

    assertThrows(RegleMetierException.class, () -> new LieuDemande(1L, codeTropLong, "Paris"));
    assertThrows(RegleMetierException.class, () -> new LieuDemande(1L, "75011", villeTropLongue));
  }
}
