package fr.bahi27.web.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AdresseVisiteurTest {

  @Test
  void une_adresse_ipv4_est_un_visiteur() {
    assertThat(AdresseVisiteur.cle("203.0.113.7")).isEqualTo("203.0.113.7");
    assertThat(AdresseVisiteur.cle("::ffff:203.0.113.7")).isEqualTo("203.0.113.7");
  }

  @Test
  void les_adresses_d_un_meme_bloc_ipv6_sont_un_seul_visiteur() {
    assertThat(AdresseVisiteur.cle("2001:db8:1:2::1"))
        .isEqualTo(AdresseVisiteur.cle("2001:db8:1:2:ffff::9"))
        .isNotEqualTo(AdresseVisiteur.cle("2001:db8:1:3::1"));
  }

  @Test
  void une_adresse_absente_ou_illisible_ne_fait_pas_d_erreur() {
    assertThat(AdresseVisiteur.cle(null)).isEqualTo("null");
    assertThat(AdresseVisiteur.cle("zz::zz")).isEqualTo("zz::zz");
  }
}
