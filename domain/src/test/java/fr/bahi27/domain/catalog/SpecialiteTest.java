package fr.bahi27.domain.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class SpecialiteTest {

  @Test
  void refuseUneSpecialiteSansCategorie() {
    assertThrows(RegleMetierException.class, () -> new Specialite(null, "Fuite d'eau", "Urgence"));
  }

  @Test
  void leMetierGeneralPorteLeNomDeSaCategorie() {
    Specialite generale =
        Specialite.generaleDe(new CategorieMetier(3L, "Serrurerie", "Portes", null, null));

    assertEquals(3L, generale.getCategorieId());
    assertEquals("Serrurerie", generale.getNom());
    assertTrue(generale.estGenerale());
    assertFalse(new Specialite(3L, "Ouverture de porte", null).estGenerale());
  }

  @Test
  void seulLeMetierGeneralAutreDemandeUnePrecision() {
    Specialite autre =
        Specialite.generaleDe(new CategorieMetier(9L, Specialite.AUTRE, null, null, null));

    assertTrue(autre.estAutre());
    assertFalse(new Specialite(1L, Specialite.AUTRE, null).estAutre());
    assertNull(new Specialite(1L, "Fuite d'eau", null).verifierPrecision("ignoree"));
    assertEquals("Vitrier", autre.verifierPrecision(" Vitrier "));
  }

  @Test
  void refuseUnNomNul() {
    assertThrows(RegleMetierException.class, () -> new Specialite(1L, null, "Urgence"));
  }

  @Test
  void refuseUnNomVide() {
    assertThrows(RegleMetierException.class, () -> new Specialite(1L, "  ", "Urgence"));
  }

  @Test
  void nettoieLeNomEtLaDescription() {
    Specialite specialite = new Specialite(1L, "  Fuite d'eau ", "  Urgence  ");

    assertEquals("Fuite d'eau", specialite.getNom());
    assertEquals("Urgence", specialite.getDescription());
  }

  @Test
  void uneDescriptionNulleOuVideDevientNulle() {
    assertNull(new Specialite(1L, "Fuite d'eau", null).getDescription());
    assertNull(new Specialite(1L, "Fuite d'eau", "  ").getDescription());
  }

  @Test
  void modifierChangeLeNomEtLaDescription() {
    Specialite specialite = new Specialite(1L, "Fuite d'eau", "Urgence");

    specialite.modifier("  Installation sanitaire ", "  Neuf ");

    assertEquals("Installation sanitaire", specialite.getNom());
    assertEquals("Neuf", specialite.getDescription());
  }

  @Test
  void modifierRefuseUnNomNul() {
    Specialite specialite = new Specialite(1L, "Fuite d'eau", "Urgence");

    assertThrows(RegleMetierException.class, () -> specialite.modifier(null, "Urgence"));
    assertEquals("Fuite d'eau", specialite.getNom());
  }

  @Test
  void reconstruitUneSpecialiteEnregistree() {
    Instant creeLe = Instant.parse("2026-11-24T10:00:00Z");
    Instant modifieLe = Instant.parse("2026-11-24T11:00:00Z");

    Specialite specialite = new Specialite(3L, 1L, "Fuite d'eau", "Urgence", creeLe, modifieLe);

    assertEquals(3L, specialite.getId());
    assertEquals(1L, specialite.getCategorieId());
    assertEquals(creeLe, specialite.getCreeLe());
    assertEquals(modifieLe, specialite.getModifieLe());
  }
}
