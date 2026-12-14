package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.configuration.AnnuaireConfiguration;
import fr.bahi27.app.entreprise.AnnuaireEntreprisesHttp;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.VerificationEntreprise;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** Le controle est actif par defaut ; desactive, aucun SIRET ne sort de l'application. */
class AnnuaireConfigurationTest {

  private static final String URL = "https://recherche-entreprises.api.gouv.fr/search";

  @Test
  void actif_le_controle_passe_par_l_api_publique() {
    VerificationEntreprise annuaire =
        new AnnuaireConfiguration()
            .verificationEntreprise(true, URL, Duration.ofSeconds(3), JsonMapper.builder().build());

    assertThat(annuaire).isInstanceOf(AnnuaireEntreprisesHttp.class);
  }

  @Test
  void desactive_chaque_siret_reste_non_controle() {
    VerificationEntreprise annuaire =
        new AnnuaireConfiguration()
            .verificationEntreprise(
                false, URL, Duration.ofSeconds(3), JsonMapper.builder().build());

    assertThat(annuaire.verifier("73282932000074")).isEqualTo(ResultatAnnuaire.NON_CONTROLE);
  }
}
