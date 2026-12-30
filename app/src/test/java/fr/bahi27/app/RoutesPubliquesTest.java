package fr.bahi27.app.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * La liste blanche est verrouillee ici : l'elargir oblige a modifier ce test, donc a le justifier.
 */
class RoutesPubliquesTest {

  @Test
  void hors_developpement_seuls_le_catalogue_le_compte_par_email_et_la_sante_sont_publiques() {
    assertThat(RoutesPubliques.motifs(false))
        .containsExactly(
            "/api/auth/inscription",
            "/api/auth/connexion",
            "/api/auth/mot-de-passe-oublie",
            "/api/auth/reinitialisation",
            "/api/auth/confirmation-email",
            "/api/auth/invitation",
            "/api/auth/invitation/acceptation",
            "/actuator/health",
            "/actuator/health/**",
            "/api/categories",
            "/api/specialites",
            "/api/paiements/webhook");
  }

  @Test
  void la_documentation_s_ajoute_uniquement_quand_elle_est_ouverte() {
    assertThat(RoutesPubliques.motifs(true))
        .containsExactly(
            "/api/auth/inscription",
            "/api/auth/connexion",
            "/api/auth/mot-de-passe-oublie",
            "/api/auth/reinitialisation",
            "/api/auth/confirmation-email",
            "/api/auth/invitation",
            "/api/auth/invitation/acceptation",
            "/actuator/health",
            "/actuator/health/**",
            "/api/categories",
            "/api/specialites",
            "/api/paiements/webhook",
            "/v3/api-docs/**",
            "/swagger-ui.html",
            "/swagger-ui/**");
  }

  @Test
  void toute_autre_route_est_protegee() {
    assertThat(RoutesPubliques.estPublique("/api/utilisateurs/moi", false)).isFalse();
    assertThat(RoutesPubliques.estPublique("/api/utilisateurs/moi/adresses/1", false)).isFalse();
    assertThat(RoutesPubliques.estPublique("/actuator/env", false)).isFalse();
    assertThat(RoutesPubliques.estPublique("/v3/api-docs", false)).isFalse();
    assertThat(RoutesPubliques.estPublique("/swagger-ui.html", false)).isFalse();
  }

  @Test
  void l_inscription_et_la_connexion_sont_publiques_dans_tous_les_cas() {
    assertThat(RoutesPubliques.estPublique("/api/auth/inscription", false)).isTrue();
    assertThat(RoutesPubliques.estPublique("/api/auth/connexion", false)).isTrue();
    assertThat(RoutesPubliques.estPublique("/actuator/health", false)).isTrue();
    assertThat(RoutesPubliques.estPublique("/v3/api-docs", true)).isTrue();
  }

  @Test
  void le_catalogue_est_public_dans_tous_les_cas() {
    assertThat(RoutesPubliques.estPublique("/api/categories", false)).isTrue();
    assertThat(RoutesPubliques.estPublique("/api/specialites", false)).isTrue();
  }
}
