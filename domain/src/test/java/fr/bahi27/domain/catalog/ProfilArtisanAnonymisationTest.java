package fr.bahi27.domain.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProfilArtisanAnonymisationTest {

  private static final Instant MAINTENANT = Instant.parse("2026-12-14T10:00:00Z");

  @Test
  void anonymiserEffaceSiretNomEtDescriptionEtSortDeLaRecherche() {
    ProfilArtisan profil =
        new ProfilArtisan(7L, "Plomberie Martin", "73282932000074", "Lyon", "Bio");
    profil.verifier(MAINTENANT);

    profil.anonymiser(MAINTENANT);

    assertNull(profil.getNumeroSiret());
    assertEquals(ProfilArtisan.NOM_COMPTE_SUPPRIME, profil.getNomAffichage());
    assertNull(profil.getDescription());
    assertFalse(profil.estDisponible());
    assertEquals(StatutVerification.REFUSE, profil.getStatutVerification());
    assertEquals(ResultatAnnuaire.NON_CONTROLE, profil.getSuivi().annuaire());
  }

  @Test
  void unProfilAnonymiseSeReconstitueSansSiret() {
    ProfilArtisan profil =
        new ProfilArtisan(
            1L,
            7L,
            "Compte supprime",
            null,
            "Lyon",
            null,
            false,
            StatutVerification.REFUSE,
            0.0,
            0,
            MAINTENANT,
            MAINTENANT,
            List.of());

    assertNull(profil.getNumeroSiret());
  }

  @Test
  void laCreationExigeToujoursUnSiret() {
    assertThrows(
        RegleMetierException.class,
        () -> new ProfilArtisan(7L, "Plomberie Martin", null, "Lyon", null));
  }
}
