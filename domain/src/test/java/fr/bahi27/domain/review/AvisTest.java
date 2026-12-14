package fr.bahi27.domain.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class AvisTest {

  private static final Instant MAINTENANT = Instant.parse("2026-12-14T10:00:00Z");

  @Test
  void la_note_va_de_un_a_cinq() {
    assertThrows(RegleMetierException.class, () -> deposer(0, null));
    assertThrows(RegleMetierException.class, () -> deposer(6, null));
    assertEquals(1, deposer(1, null).getNote());
    assertEquals(5, deposer(5, null).getNote());
  }

  @Test
  void le_commentaire_est_facultatif_et_court() {
    assertNull(deposer(4, "   ").getCommentaire());
    assertEquals("Travail soigne", deposer(4, "  Travail soigne ").getCommentaire());
    assertEquals(500, deposer(4, "a".repeat(500)).getCommentaire().length());
    assertThrows(RegleMetierException.class, () -> deposer(4, "a".repeat(501)));
  }

  @Test
  void un_avis_exige_sa_mission_son_artisan_et_son_client() {
    assertThrows(RegleMetierException.class, () -> Avis.deposer(null, 2L, 3L, 4, null, MAINTENANT));
    assertThrows(RegleMetierException.class, () -> Avis.deposer(1L, null, 3L, 4, null, MAINTENANT));
    assertThrows(RegleMetierException.class, () -> Avis.deposer(1L, 2L, null, 4, null, MAINTENANT));
  }

  @Test
  void masquer_garde_la_premiere_date() {
    Avis avis = deposer(2, "Retard");
    assertTrue(avis.estVisible());
    avis.masquer(MAINTENANT);
    avis.masquer(MAINTENANT.plusSeconds(60));
    assertFalse(avis.estVisible());
    assertEquals(MAINTENANT, avis.getMasqueLe());
  }

  @Test
  void la_suppression_du_compte_retire_le_commentaire_et_garde_la_note() {
    Avis avis = deposer(5, "Parfait, Camille du 3e etage");
    avis.retirerCommentaire();
    assertNull(avis.getCommentaire());
    assertEquals(5, avis.getNote());
  }

  @Test
  void la_moyenne_est_arrondie_a_une_decimale() {
    assertEquals(4.3, new NoteArtisan(13 / 3.0, 3).moyenne());
    assertEquals(0.0, NoteArtisan.AUCUN_AVIS.moyenne());
  }

  private static Avis deposer(int note, String commentaire) {
    return Avis.deposer(1L, 2L, 3L, note, commentaire, MAINTENANT);
  }
}
