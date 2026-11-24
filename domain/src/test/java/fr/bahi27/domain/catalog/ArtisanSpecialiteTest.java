package fr.bahi27.domain.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ArtisanSpecialiteTest {

  @Test
  void refuseUneSpecialiteSansIdentifiant() {
    assertThrows(RegleMetierException.class, () -> new ArtisanSpecialite(null, 4500L, 5));
  }

  @Test
  void refuseUnTarifNul() {
    assertThrows(RegleMetierException.class, () -> new ArtisanSpecialite(1L, null, 5));
  }

  @Test
  void refuseUnTarifAZero() {
    assertThrows(RegleMetierException.class, () -> new ArtisanSpecialite(1L, 0L, 5));
  }

  @Test
  void refuseUnTarifNegatif() {
    assertThrows(RegleMetierException.class, () -> new ArtisanSpecialite(1L, -100L, 5));
  }

  @Test
  void refuseUneExperienceNegative() {
    assertThrows(RegleMetierException.class, () -> new ArtisanSpecialite(1L, 4500L, -1));
  }

  @Test
  void accepteUneExperienceAZero() {
    ArtisanSpecialite specialite = new ArtisanSpecialite(1L, 4500L, 0);

    assertEquals(0, specialite.getAnneesExperience());
    assertEquals(4500L, specialite.getTarifHoraireIndicatifCentimes());
  }

  @Test
  void modifierChangeLeTarifEtLExperience() {
    ArtisanSpecialite specialite = new ArtisanSpecialite(1L, 4500L, 2);

    specialite.modifier(5200L, 7);

    assertEquals(5200L, specialite.getTarifHoraireIndicatifCentimes());
    assertEquals(7, specialite.getAnneesExperience());
  }

  @Test
  void modifierRefuseUnTarifInvalide() {
    ArtisanSpecialite specialite = new ArtisanSpecialite(1L, 4500L, 2);

    assertThrows(RegleMetierException.class, () -> specialite.modifier(0L, 3));
    assertEquals(4500L, specialite.getTarifHoraireIndicatifCentimes());
    assertEquals(2, specialite.getAnneesExperience());
  }

  @Test
  void modifierRefuseUneExperienceNegative() {
    ArtisanSpecialite specialite = new ArtisanSpecialite(1L, 4500L, 2);

    assertThrows(RegleMetierException.class, () -> specialite.modifier(4500L, -2));
    assertEquals(2, specialite.getAnneesExperience());
  }

  @Test
  void reconstruitUnLienEnregistre() {
    Instant creeLe = Instant.parse("2026-11-24T10:00:00Z");
    Instant modifieLe = Instant.parse("2026-11-24T11:00:00Z");

    ArtisanSpecialite specialite = new ArtisanSpecialite(9L, 2L, 6000L, 12, creeLe, modifieLe);

    assertEquals(9L, specialite.getId());
    assertEquals(2L, specialite.getSpecialiteId());
    assertEquals(creeLe, specialite.getCreeLe());
    assertEquals(modifieLe, specialite.getModifieLe());
  }
}
