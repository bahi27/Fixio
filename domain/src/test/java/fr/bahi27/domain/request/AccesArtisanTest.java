package fr.bahi27.domain.request;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class AccesArtisanTest {

  private static final Instant MAINTENANT = Instant.parse("2026-06-01T10:00:00Z");
  private static final Long SPECIALITE = 7L;

  @Test
  void unArtisanVerifieDeLaSpecialiteVoitUneDemandePubliee() {
    Demande demande = demande(StatutDemande.PUBLIEE);

    assertTrue(new AccesArtisan(true, List.of(3L, SPECIALITE), false).peutConsulter(demande));
  }

  @Test
  void unArtisanNonVerifieOuDUneAutreSpecialiteNeVoitRien() {
    Demande demande = demande(StatutDemande.PUBLIEE);

    assertFalse(new AccesArtisan(false, List.of(SPECIALITE), false).peutConsulter(demande));
    assertFalse(new AccesArtisan(true, List.of(3L), false).peutConsulter(demande));
  }

  @Test
  void uneDemandeAttribueeNEstVisibleQueDeLArtisanRetenu() {
    Demande demande = demande(StatutDemande.ATTRIBUEE);

    assertTrue(new AccesArtisan(true, List.of(SPECIALITE), true).peutConsulter(demande));
    assertFalse(new AccesArtisan(true, List.of(SPECIALITE), false).peutConsulter(demande));
  }

  @Test
  void unBrouillonUneDemandeAnnuleeOuTermineeNeSontJamaisVisibles() {
    AccesArtisan toutPermis = new AccesArtisan(true, List.of(SPECIALITE), true);

    assertFalse(toutPermis.peutConsulter(demande(StatutDemande.BROUILLON)));
    assertFalse(toutPermis.peutConsulter(demande(StatutDemande.ANNULEE)));
    assertFalse(toutPermis.peutConsulter(demande(StatutDemande.TERMINEE)));
  }

  private static Demande demande(StatutDemande statut) {
    return new Demande(
        1L,
        42L,
        SPECIALITE,
        new LieuDemande(8L, "75011", "Paris"),
        "Titre",
        "Description",
        1L,
        2L,
        NiveauUrgence.NORMALE,
        MAINTENANT.plus(Duration.ofDays(2)),
        statut,
        MAINTENANT,
        MAINTENANT);
  }
}
