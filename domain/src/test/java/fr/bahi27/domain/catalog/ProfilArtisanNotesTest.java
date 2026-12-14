package fr.bahi27.domain.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ProfilArtisanNotesTest {

  private static final Instant MAINTENANT = Instant.parse("2026-12-14T10:00:00Z");

  @Test
  void les_notes_suivent_les_avis_visibles() {
    ProfilArtisan profil = profil();
    profil.mettreAJourNotes(4.5, 2, MAINTENANT);
    assertEquals(4.5, profil.getNoteMoyenne());
    assertEquals(2, profil.getNombreAvis());
    assertEquals(MAINTENANT, profil.getModifieLe());
    profil.mettreAJourNotes(0, 0, MAINTENANT);
    assertEquals(0, profil.getNombreAvis());
  }

  @Test
  void une_note_hors_bornes_est_refusee() {
    ProfilArtisan profil = profil();
    assertThrows(RegleMetierException.class, () -> profil.mettreAJourNotes(5.1, 1, MAINTENANT));
    assertThrows(RegleMetierException.class, () -> profil.mettreAJourNotes(-1, 1, MAINTENANT));
    assertThrows(RegleMetierException.class, () -> profil.mettreAJourNotes(4, -1, MAINTENANT));
    assertThrows(RegleMetierException.class, () -> profil.mettreAJourNotes(4, 0, MAINTENANT));
  }

  private static ProfilArtisan profil() {
    return new ProfilArtisan(7L, "Plomberie Martin", "73282932000074", "Lyon", null);
  }
}
