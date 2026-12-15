package fr.bahi27.domain.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CommissionTest {

  @ParameterizedTest
  @CsvSource({
    "10, 12000, 1200",
    "10, 12345, 1234",
    "10, 9, 0",
    "10, 1, 0",
    "0, 12000, 0",
    "15, 9999, 1499",
    "99, 100, 99",
    "99, 1, 0"
  })
  void la_commission_est_arrondie_au_centime_inferieur(int pourcentage, long brut, long attendu) {
    assertEquals(attendu, new Commission(pourcentage).sur(brut));
  }

  @Test
  void l_artisan_recoit_toujours_au_moins_un_centime() {
    Commission maximum = new Commission(Commission.MAXIMUM);
    for (long brut = 1; brut <= 500; brut++) {
      assertEquals(true, brut - maximum.sur(brut) >= 1, "brut " + brut);
    }
  }

  @Test
  void un_pourcentage_hors_bornes_ou_un_montant_non_positif_sont_refuses() {
    assertThrows(RegleMetierException.class, () -> new Commission(-1));
    assertThrows(RegleMetierException.class, () -> new Commission(100));
    assertThrows(RegleMetierException.class, () -> new Commission(10).sur(0));
    assertThrows(ArithmeticException.class, () -> new Commission(10).sur(Long.MAX_VALUE));
  }
}
