package fr.bahi27.web.request;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Ajouter un champ a la vue artisan doit etre un choix conscient : la liste est verrouillee. */
class DemandeArtisanReponseTest {

  @Test
  void la_vue_artisan_ne_contient_aucune_donnee_personnelle_du_client() {
    assertThat(
            Arrays.stream(DemandeArtisanReponse.class.getRecordComponents())
                .map(RecordComponent::getName))
        .containsExactly(
            "id",
            "specialiteId",
            "precisionMetier",
            "titre",
            "description",
            "budgetMinCentimes",
            "budgetMaxCentimes",
            "urgence",
            "dateInterventionSouhaitee",
            "ville",
            "codePostal",
            "statut",
            "creeLe");
  }

  @Test
  void le_detail_n_ajoute_que_les_pieces_jointes_sans_cle_de_stockage() {
    assertThat(
            Arrays.stream(DemandeArtisanDetailReponse.class.getRecordComponents())
                .map(RecordComponent::getName))
        .containsExactly("demande", "piecesJointes");
    assertThat(
            Arrays.stream(PieceJointeReponse.class.getRecordComponents())
                .map(RecordComponent::getName))
        .containsExactly("id", "nomFichier", "typeMime", "tailleOctets", "creeLe");
  }
}
