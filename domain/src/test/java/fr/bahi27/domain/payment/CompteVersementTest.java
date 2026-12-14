package fr.bahi27.domain.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class CompteVersementTest {

  private static final Instant T0 = Instant.parse("2030-01-01T10:00:00Z");
  private static final Instant T1 = T0.plusSeconds(60);

  @Test
  void un_compte_ouvert_attend_puis_devient_actif_puis_restreint() {
    CompteVersement compte = CompteVersement.ouvrir(7L, "acct_1", T0);
    assertEquals(EtatCompteVersement.EN_ATTENTE, compte.getEtat());
    assertFalse(compte.estActif());

    assertTrue(compte.changerEtat(EtatCompteVersement.ACTIF, T1));
    assertTrue(compte.estActif());
    assertEquals(T1, compte.getEtatLe());
    assertEquals(T0, compte.getCreeLe());

    assertFalse(compte.changerEtat(EtatCompteVersement.ACTIF, T1.plusSeconds(5)));
    assertFalse(compte.changerEtat(null, T1.plusSeconds(5)));
    assertEquals(T1, compte.getEtatLe());
    assertTrue(compte.changerEtat(EtatCompteVersement.RESTREINT, T1.plusSeconds(9)));
    assertFalse(compte.estActif());
  }

  @Test
  void un_compte_exige_un_artisan_un_identifiant_et_ses_dates() {
    assertThrows(RegleMetierException.class, () -> CompteVersement.ouvrir(null, "acct_1", T0));
    assertThrows(RegleMetierException.class, () -> CompteVersement.ouvrir(7L, " ", T0));
    assertThrows(RegleMetierException.class, () -> CompteVersement.ouvrir(7L, null, T0));
    assertThrows(RegleMetierException.class, () -> CompteVersement.ouvrir(7L, "acct_1", null));
    assertThrows(
        RegleMetierException.class, () -> new CompteVersement(1L, 7L, "acct_1", null, T0, T0));
  }
}
