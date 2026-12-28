package fr.bahi27.web.mission;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Liste exacte des champs : en ajouter un oblige a relire qui a le droit de le voir. */
class MissionReponsesTest {

  @Test
  void le_resume_n_a_ni_rue_ni_coordonnees() {
    assertThat(noms(MissionReponse.class))
        .containsExactly(
            "id",
            "offreId",
            "statut",
            "prixFinalCentimes",
            "ville",
            "datePlanifiee",
            "dateDebut",
            "dateFin",
            "creeLe",
            "motifAnnulation",
            "paiementEnvoyeLe",
            "paiementRecuLe");
  }

  @Test
  void le_client_ne_voit_de_l_artisan_que_son_nom_public_son_telephone_et_ses_moyens_de_paiement() {
    assertThat(noms(MissionClientDetailReponse.class))
        .containsExactly(
            "mission",
            "demandeId",
            "titreDemande",
            "adresse",
            "artisanNomAffichage",
            "artisanTelephone",
            "moyensPaiement",
            "artisanPhoto");
  }

  @Test
  void l_artisan_ne_voit_du_client_que_son_prenom_son_telephone_et_l_adresse() {
    assertThat(noms(MissionArtisanDetailReponse.class))
        .containsExactly(
            "mission",
            "demandeId",
            "titreDemande",
            "adresse",
            "clientPrenom",
            "clientTelephone",
            "clientPhoto");
    assertThat(noms(AdresseMissionReponse.class))
        .containsExactly("rue", "codePostal", "ville", "pays");
  }

  private static String[] noms(Class<?> type) {
    return Arrays.stream(type.getRecordComponents())
        .map(RecordComponent::getName)
        .toArray(String[]::new);
  }
}
