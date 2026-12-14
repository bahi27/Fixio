package fr.bahi27.domain.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class JetonCourrielTest {

  private static final Instant MAINTENANT = Instant.parse("2026-12-14T10:00:00Z");

  @Test
  void un_lien_de_reinitialisation_vaut_une_heure_et_une_seule_fois() {
    JetonCourriel jeton =
        JetonCourriel.nouveau(1L, UsageJeton.REINITIALISATION_MOT_DE_PASSE, "e", MAINTENANT);

    assertEquals(MAINTENANT.plus(Duration.ofHours(1)), jeton.getExpireLe());
    jeton.utiliser(UsageJeton.REINITIALISATION_MOT_DE_PASSE, MAINTENANT.plusSeconds(60));
    assertEquals(MAINTENANT.plusSeconds(60), jeton.getUtiliseLe());
    RegleMetierException deuxieme =
        assertThrows(
            RegleMetierException.class,
            () -> jeton.utiliser(UsageJeton.REINITIALISATION_MOT_DE_PASSE, MAINTENANT));
    assertEquals(JetonCourriel.LIEN_INVALIDE, deuxieme.getMessage());
  }

  @Test
  void refuse_un_jeton_expire_ou_d_un_autre_usage_avec_le_meme_message() {
    JetonCourriel jeton = JetonCourriel.nouveau(1L, UsageJeton.CONFIRMATION_EMAIL, "e", MAINTENANT);

    assertEquals(MAINTENANT.plus(Duration.ofHours(48)), jeton.getExpireLe());
    assertThrows(
        RegleMetierException.class,
        () -> jeton.utiliser(UsageJeton.REINITIALISATION_MOT_DE_PASSE, MAINTENANT));
    assertThrows(
        RegleMetierException.class,
        () -> jeton.utiliser(UsageJeton.CONFIRMATION_EMAIL, jeton.getExpireLe()));
    assertThrows(
        RegleMetierException.class,
        () ->
            new JetonCourriel(
                null, null, UsageJeton.CONFIRMATION_EMAIL, "e", MAINTENANT, MAINTENANT, null));
    assertThrows(
        RegleMetierException.class,
        () -> new JetonCourriel(null, 1L, null, "e", MAINTENANT, MAINTENANT, null));
    assertThrows(
        RegleMetierException.class,
        () ->
            new JetonCourriel(
                null, 1L, UsageJeton.CONFIRMATION_EMAIL, " ", MAINTENANT, MAINTENANT, null));
  }
}
