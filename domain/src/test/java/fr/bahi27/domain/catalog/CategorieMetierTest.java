package fr.bahi27.domain.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class CategorieMetierTest {

  @Test
  void refuseUnNomNul() {
    assertThrows(RegleMetierException.class, () -> new CategorieMetier(null, "Plomberie"));
  }

  @Test
  void refuseUnNomVide() {
    assertThrows(RegleMetierException.class, () -> new CategorieMetier("   ", "Plomberie"));
  }

  @Test
  void nettoieLeNomEtLaDescription() {
    CategorieMetier categorie = new CategorieMetier("  Plomberie  ", "  Tuyauterie  ");

    assertEquals("Plomberie", categorie.getNom());
    assertEquals("Tuyauterie", categorie.getDescription());
  }

  @Test
  void uneDescriptionNulleOuVideDevientNulle() {
    assertNull(new CategorieMetier("Plomberie", null).getDescription());
    assertNull(new CategorieMetier("Plomberie", "   ").getDescription());
  }

  @Test
  void modifierChangeLeNomEtLaDescription() {
    CategorieMetier categorie = new CategorieMetier("Plomberie", "Tuyauterie");

    categorie.modifier("  Electricite ", " Installation ");

    assertEquals("Electricite", categorie.getNom());
    assertEquals("Installation", categorie.getDescription());
  }

  @Test
  void modifierRefuseUnNomVide() {
    CategorieMetier categorie = new CategorieMetier("Plomberie", "Tuyauterie");

    assertThrows(RegleMetierException.class, () -> categorie.modifier(" ", "Tuyauterie"));
    assertEquals("Plomberie", categorie.getNom());
  }

  @Test
  void reconstruitUneCategorieEnregistree() {
    Instant creeLe = Instant.parse("2026-11-24T10:00:00Z");
    Instant modifieLe = Instant.parse("2026-11-24T11:00:00Z");

    CategorieMetier categorie = new CategorieMetier(7L, "Plomberie", null, creeLe, modifieLe);

    assertEquals(7L, categorie.getId());
    assertEquals(creeLe, categorie.getCreeLe());
    assertEquals(modifieLe, categorie.getModifieLe());
  }
}
