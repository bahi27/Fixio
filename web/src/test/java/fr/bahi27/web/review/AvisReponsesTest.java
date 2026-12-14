package fr.bahi27.web.review;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** L'avis est lu par l'artisan (autre role que son auteur) : liste de champs verrouillee. */
class AvisReponsesTest {

  @Test
  void l_avis_lu_par_l_artisan_ne_porte_que_note_commentaire_et_date() {
    assertThat(noms(AvisReponse.class)).containsExactly("id", "note", "commentaire", "creeLe");
  }

  @Test
  void l_avis_vu_par_l_admin_ne_cite_pas_le_client() {
    assertThat(noms(AvisAdminReponse.class))
        .containsExactly(
            "id", "missionId", "profilArtisanId", "note", "commentaire", "creeLe", "masque");
  }

  private static String[] noms(Class<?> type) {
    return Arrays.stream(type.getRecordComponents())
        .map(RecordComponent::getName)
        .toArray(String[]::new);
  }
}
