package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.LancementReel;
import fr.bahi27.app.support.LancementReel.Resultat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Vrai lancement dans une autre JVM : une variable absente empeche le demarrage. */
class DemarrageProductionTest {

  private static final Map<String, String> COMPLETES =
      Map.of(
          "DATABASE_URL", "jdbc:postgresql://localhost:1/absente",
          "DATABASE_USERNAME", "utilisateur",
          "DATABASE_PASSWORD", "mot-de-passe-tres-secret",
          "BAHI27_ORIGINES_AUTORISEES", "https://exemple.fr",
          "BAHI27_ADMIN_EMAIL", "admin@exemple.fr",
          "BAHI27_ADMIN_MOT_DE_PASSE", "autre-secret-solide",
          "BAHI27_STOCKAGE_DOSSIER", "/tmp/inutilise");

  @ParameterizedTest
  @ValueSource(strings = {"", "prod"})
  void sans_aucune_variable_le_demarrage_echoue_en_les_nommant_toutes(String profil)
      throws Exception {
    Resultat resultat = LancementReel.demarrer(options(profil), Map.of());

    assertThat(resultat.code()).isEqualTo(1);
    assertThat(resultat.sortie()).contains("refuse de demarrer").contains(COMPLETES.keySet());
  }

  @Test
  void la_seule_variable_absente_est_nommee_et_aucune_valeur_n_est_affichee() throws Exception {
    Map<String, String> variables = new HashMap<>(COMPLETES);
    variables.remove("BAHI27_ADMIN_EMAIL");

    Resultat resultat = LancementReel.demarrer(options("prod"), variables);

    assertThat(resultat.code()).isEqualTo(1);
    assertThat(resultat.sortie())
        .contains("la variable d'environnement BAHI27_ADMIN_EMAIL est obligatoire")
        .doesNotContain("DATABASE_URL", "mot-de-passe-tres-secret", "autre-secret-solide");
  }

  @ParameterizedTest
  @ValueSource(strings = {"*", "https://*.exemple.fr", "http://exemple.fr", "https://a.fr/chemin"})
  void une_origine_trop_large_ou_non_chiffree_empeche_le_demarrage(String origine)
      throws Exception {
    Map<String, String> variables = new HashMap<>(COMPLETES);
    variables.put("BAHI27_ORIGINES_AUTORISEES", origine);

    Resultat resultat = LancementReel.demarrer(options("prod"), variables);

    assertThat(resultat.code()).isEqualTo(1);
    assertThat(resultat.sortie()).contains("BAHI27_ORIGINES_AUTORISEES n'accepte que");
  }

  private static List<String> options(String profil) {
    return profil.isEmpty() ? List.of() : List.of("--spring.profiles.active=" + profil);
  }
}
