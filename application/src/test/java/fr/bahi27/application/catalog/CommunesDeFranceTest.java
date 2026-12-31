package fr.bahi27.application.catalog;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CommunesDeFranceTest {

  @Test
  void a_moins_de_100_km_une_ville_est_proche_au_dela_elle_est_trop_loin() {
    Set<String> tropLoin = CommunesDeFrance.codesPostauxTropLoin("Lyon");

    assertFalse(tropLoin.contains("69003"), "Lyon");
    assertFalse(tropLoin.contains("42000"), "Saint-Etienne, 50 km");
    assertFalse(tropLoin.contains("38000"), "Grenoble, 95 km");
    assertTrue(tropLoin.contains("21000"), "Dijon, 175 km");
    assertTrue(tropLoin.contains("75001"), "Paris");
    assertTrue(tropLoin.contains("97400"), "La Reunion");
  }

  @ParameterizedTest
  @ValueSource(strings = {"Saint-Étienne", "SAINT ETIENNE", "st etienne", "Saint-Etienne 42000"})
  void la_ville_est_reconnue_quelle_que_soit_son_ecriture(String ville) {
    assertTrue(CommunesDeFrance.codesPostauxTropLoin(ville).contains("75001"));
  }

  @Test
  void une_ville_inconnue_ne_limite_rien() {
    assertTrue(CommunesDeFrance.codesPostauxTropLoin("Marseile").isEmpty());
  }

  @Test
  void etre_proche_d_une_des_villes_du_meme_nom_suffit() {
    Set<String> tropLoin = CommunesDeFrance.codesPostauxTropLoin("Saint-Denis");

    assertFalse(tropLoin.contains("75001"));
    assertFalse(tropLoin.contains("97400"));
    assertTrue(tropLoin.contains("67000"));
  }
}
