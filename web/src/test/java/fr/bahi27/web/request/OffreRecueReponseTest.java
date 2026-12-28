package fr.bahi27.web.request;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.application.catalog.ArtisanPublic;
import fr.bahi27.application.request.OffreRecue;
import fr.bahi27.domain.catalog.MoyenPaiement;
import fr.bahi27.domain.request.Offre;
import java.lang.reflect.RecordComponent;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** La vue client d'une offre ne doit jamais montrer l'identite legale de l'artisan. */
class OffreRecueReponseTest {

  @Test
  void l_artisan_n_expose_que_ses_champs_publics() {
    assertThat(noms(OffreRecueReponse.ArtisanOffreReponse.class))
        .containsExactly(
            "nomAffichage",
            "noteMoyenne",
            "nombreAvis",
            "tarifHoraireIndicatifCentimes",
            "villeIntervention",
            "moyensPaiement",
            "photo");
    assertThat(noms(OffreRecueReponse.class))
        .containsExactly(
            "id",
            "prixProposeCentimes",
            "description",
            "dureeEstimeeHeures",
            "dateExpiration",
            "statut",
            "creeLe",
            "artisan");
  }

  @Test
  void la_conversion_reprend_l_offre_et_l_artisan_ou_rien_s_il_manque() {
    Offre offre =
        new Offre(1L, 2L, 300L, "Desc", 1.5, Instant.now().plus(Duration.ofDays(2)), Instant.now());
    ArtisanPublic artisan =
        new ArtisanPublic(
            2L, "Plomberie Durand", 4.5, 3, 4000L, "Lyon", Set.of(MoyenPaiement.CHEQUE));

    OffreRecueReponse avec = OffreRecueReponse.depuis(new OffreRecue(offre, artisan), "/photo?v=1");
    OffreRecueReponse sans = OffreRecueReponse.depuis(new OffreRecue(offre, null), null);

    assertThat(avec.prixProposeCentimes()).isEqualTo(300L);
    assertThat(avec.artisan().nomAffichage()).isEqualTo("Plomberie Durand");
    assertThat(avec.artisan().nombreAvis()).isEqualTo(3);
    assertThat(avec.artisan().moyensPaiement()).containsExactly(MoyenPaiement.CHEQUE);
    assertThat(avec.artisan().photo()).isEqualTo("/photo?v=1");
    assertThat(sans.artisan()).isNull();
  }

  private static String[] noms(Class<?> type) {
    return Arrays.stream(type.getRecordComponents())
        .map(RecordComponent::getName)
        .toArray(String[]::new);
  }
}
