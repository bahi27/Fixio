package fr.bahi27.domain.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import org.junit.jupiter.api.Test;

class ProfilArtisanVilleTest {

  private static final String SIRET_VALIDE = "73282932000074";

  @Test
  void refuseUneVilleNulle() {
    assertThrows(
        RegleMetierException.class,
        () -> new ProfilArtisan(1L, "Plomberie Durand", SIRET_VALIDE, null, "Plombier"));
  }

  @Test
  void refuseUneVilleVide() {
    assertThrows(
        RegleMetierException.class,
        () -> new ProfilArtisan(1L, "Plomberie Durand", SIRET_VALIDE, "   ", "Plombier"));
  }

  @Test
  void nettoieLesEspacesDeLaVilleSaisie() {
    ProfilArtisan profil =
        new ProfilArtisan(1L, "Plomberie Durand", SIRET_VALIDE, "  Saint   Etienne ", "Plombier");

    assertEquals("Saint Etienne", profil.getVilleIntervention());
  }

  @Test
  void normaliseLaVillePourLaRecherche() {
    ProfilArtisan profil =
        new ProfilArtisan(1L, "Plomberie Durand", SIRET_VALIDE, "  Saint-Étienne ", "Plombier");

    assertEquals("Saint-Étienne", profil.getVilleIntervention());
    assertEquals("saint-etienne", profil.getVilleNormalisee());
  }

  @Test
  void normaliseUneVilleSansAccentEnMinuscules() {
    assertEquals("evry-courcouronnes", TexteProfilArtisan.normaliserVille("Évry-Courcouronnes"));
    assertEquals("nimes", TexteProfilArtisan.normaliserVille("  NÎMES  "));
  }

  @Test
  void normaliserVilleRefuseUneVilleVide() {
    assertThrows(RegleMetierException.class, () -> TexteProfilArtisan.normaliserVille(" "));
    assertThrows(RegleMetierException.class, () -> TexteProfilArtisan.normaliserVille(null));
  }

  @Test
  void refuseUneVilleTropLongue() {
    String villeTropLongue = "a".repeat(ProfilArtisan.LONGUEUR_MAX_VILLE + 1);

    assertThrows(
        RegleMetierException.class,
        () -> new ProfilArtisan(1L, "Plomberie Durand", SIRET_VALIDE, villeTropLongue, "Plombier"));
  }

  @Test
  void accepteUneVilleDeLaLongueurMaximale() {
    String villeMaximale = "a".repeat(ProfilArtisan.LONGUEUR_MAX_VILLE);

    ProfilArtisan profil =
        new ProfilArtisan(1L, "Plomberie Durand", SIRET_VALIDE, villeMaximale, "Plombier");

    assertEquals(villeMaximale, profil.getVilleIntervention());
  }

  @Test
  void changerDeVilleMetAJourLaFormeNormalisee() {
    ProfilArtisan profil =
        new ProfilArtisan(1L, "Plomberie Durand", SIRET_VALIDE, "Lyon", "Plombier");

    profil.changerVilleIntervention("  Aix-en-Provence ");

    assertEquals("Aix-en-Provence", profil.getVilleIntervention());
    assertEquals("aix-en-provence", profil.getVilleNormalisee());
  }

  @Test
  void changerDeVilleRefuseUneVilleVideEtGardeLAncienne() {
    ProfilArtisan profil =
        new ProfilArtisan(1L, "Plomberie Durand", SIRET_VALIDE, "Lyon", "Plombier");

    assertThrows(RegleMetierException.class, () -> profil.changerVilleIntervention("  "));

    assertEquals("Lyon", profil.getVilleIntervention());
    assertEquals("lyon", profil.getVilleNormalisee());
  }
}
