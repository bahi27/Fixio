package fr.bahi27.domain.request;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AccesArtisanTest {

  private static final Instant MAINTENANT = Instant.parse("2026-06-01T10:00:00Z");
  private static final Long SPECIALITE = 7L;

  @Test
  void unArtisanVerifieDeLaSpecialiteVoitUneDemandePubliee() {
    Demande demande = demande(StatutDemande.PUBLIEE);

    assertTrue(
        new AccesArtisan(true, List.of(3L, SPECIALITE), Set.of(), false).peutConsulter(demande));
  }

  @Test
  void unArtisanNonVerifieOuDUneAutreSpecialiteNeVoitRien() {
    Demande demande = demande(StatutDemande.PUBLIEE);

    assertFalse(
        new AccesArtisan(false, List.of(SPECIALITE), Set.of(), false).peutConsulter(demande));
    assertFalse(new AccesArtisan(true, List.of(3L), Set.of(), false).peutConsulter(demande));
  }

  @Test
  void uneDemandeTropLoinNEstPasVisible() {
    Demande demande = demande(StatutDemande.PUBLIEE);
    Set<String> tropLoin = Set.of(demande.getCodePostal());

    assertFalse(
        new AccesArtisan(true, List.of(SPECIALITE), tropLoin, false).peutConsulter(demande));
  }

  @Test
  void uneDemandeAttribueeNEstVisibleQueDeLArtisanRetenu() {
    Demande demande = demande(StatutDemande.ATTRIBUEE);

    assertTrue(new AccesArtisan(true, List.of(SPECIALITE), Set.of(), true).peutConsulter(demande));
    assertFalse(
        new AccesArtisan(true, List.of(SPECIALITE), Set.of(), false).peutConsulter(demande));
  }

  @Test
  void unBrouillonUneDemandeAnnuleeOuTermineeNeSontJamaisVisibles() {
    AccesArtisan toutPermis = new AccesArtisan(true, List.of(SPECIALITE), Set.of(), true);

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
