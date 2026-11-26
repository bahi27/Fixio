package fr.bahi27.domain.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ProfilArtisanNomAffichageTest {

  private static final String SIRET_VALIDE = "73282932000074";

  @Test
  void refuseUnNomNul() {
    assertThrows(
        RegleMetierException.class, () -> new ProfilArtisan(1L, null, SIRET_VALIDE, "Lyon", null));
  }

  @Test
  void refuseUnNomVide() {
    assertThrows(
        RegleMetierException.class, () -> new ProfilArtisan(1L, "   ", SIRET_VALIDE, "Lyon", null));
  }

  @Test
  void refuseUnNomTropCourt() {
    assertThrows(
        RegleMetierException.class, () -> new ProfilArtisan(1L, "A", SIRET_VALIDE, "Lyon", null));
  }

  @Test
  void refuseUnNomTropLong() {
    String nomTropLong = "a".repeat(ProfilArtisan.LONGUEUR_MAX_NOM_AFFICHAGE + 1);

    assertThrows(
        RegleMetierException.class,
        () -> new ProfilArtisan(1L, nomTropLong, SIRET_VALIDE, "Lyon", null));
  }

  @Test
  void accepteUnNomDeDeuxCaracteresEtUnNomDeLongueurMaximale() {
    String nomMaximal = "a".repeat(ProfilArtisan.LONGUEUR_MAX_NOM_AFFICHAGE);

    assertEquals("At", new ProfilArtisan(1L, "At", SIRET_VALIDE, "Lyon", null).getNomAffichage());
    assertEquals(
        nomMaximal,
        new ProfilArtisan(1L, nomMaximal, SIRET_VALIDE, "Lyon", null).getNomAffichage());
  }

  @Test
  void nettoieLesEspacesDuNom() {
    ProfilArtisan profil =
        new ProfilArtisan(1L, "  Plomberie   Durand  ", SIRET_VALIDE, "Lyon", null);

    assertEquals("Plomberie Durand", profil.getNomAffichage());
  }

  @Test
  void leNomPeutEtreModifieEtLaDateDeModificationAvance() {
    Instant creeLe = Instant.parse("2026-11-24T10:00:00Z");
    ProfilArtisan profil =
        new ProfilArtisan(
            5L,
            1L,
            "Plomberie Durand",
            SIRET_VALIDE,
            "Lyon",
            null,
            true,
            StatutVerification.EN_ATTENTE,
            0.0,
            0,
            creeLe,
            creeLe,
            java.util.List.of());

    profil.changerNomAffichage("  Electricite   Martin ");

    assertEquals("Electricite Martin", profil.getNomAffichage());
    assertTrue(profil.getModifieLe().isAfter(creeLe));
  }

  @Test
  void refuseDeRemplacerLeNomParUnNomVide() {
    ProfilArtisan profil = new ProfilArtisan(1L, "Plomberie Durand", SIRET_VALIDE, "Lyon", null);

    assertThrows(RegleMetierException.class, () -> profil.changerNomAffichage(" "));
  }
}
