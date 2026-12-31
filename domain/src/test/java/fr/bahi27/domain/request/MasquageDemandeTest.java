package fr.bahi27.domain.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MasquageDemandeTest {

  private static final Instant MAINTENANT = Instant.parse("2026-06-01T10:00:00Z");
  private static final Instant PLUS_TARD = MAINTENANT.plus(Duration.ofHours(1));

  @Test
  void une_demande_masquee_ne_recoit_plus_d_offre_ni_n_est_vue_des_artisans() {
    Demande demande = demande(StatutDemande.PUBLIEE, null);

    demande.masquer(PLUS_TARD);

    assertTrue(demande.estMasquee());
    assertEquals(PLUS_TARD, demande.getMasqueeLe());
    assertEquals(PLUS_TARD, demande.getModifieLe());
    assertFalse(demande.peutRecevoirOffre());
    assertFalse(new AccesArtisan(true, List.of(7L), Set.of(), false).peutConsulter(demande));
  }

  @Test
  void une_demande_masquee_ne_peut_pas_etre_attribuee_ni_masquee_deux_fois() {
    Demande demande = demande(StatutDemande.PUBLIEE, MAINTENANT);

    assertThrows(RegleMetierException.class, () -> demande.attribuer(PLUS_TARD));
    assertThrows(RegleMetierException.class, () -> demande.masquer(PLUS_TARD));
  }

  @Test
  void demasquer_rend_la_demande_aux_artisans() {
    Demande demande = demande(StatutDemande.PUBLIEE, MAINTENANT);

    demande.demasquer(PLUS_TARD);

    assertNull(demande.getMasqueeLe());
    assertTrue(demande.peutRecevoirOffre());
    assertThrows(RegleMetierException.class, () -> demande.demasquer(PLUS_TARD));
  }

  @Test
  void seule_une_demande_publiee_se_masque() {
    for (StatutDemande statut : StatutDemande.values()) {
      if (statut != StatutDemande.PUBLIEE) {
        Demande demande = demande(statut, null);
        assertThrows(RegleMetierException.class, () -> demande.masquer(PLUS_TARD), statut.name());
      }
    }
  }

  @Test
  void l_ancienne_reconstitution_donne_une_demande_visible() {
    Demande demande =
        new Demande(
            1L,
            42L,
            7L,
            new LieuDemande(8L, "75011", "Paris"),
            "Titre",
            "Description",
            1L,
            2L,
            NiveauUrgence.NORMALE,
            MAINTENANT.plus(Duration.ofDays(7)),
            StatutDemande.PUBLIEE,
            MAINTENANT,
            MAINTENANT);

    assertFalse(demande.estMasquee());
  }

  private static Demande demande(StatutDemande statut, Instant masqueeLe) {
    return new Demande(
        1L,
        42L,
        7L,
        new LieuDemande(8L, "75011", "Paris"),
        "Titre",
        "Description",
        1L,
        2L,
        NiveauUrgence.NORMALE,
        MAINTENANT.plus(Duration.ofDays(7)),
        statut,
        MAINTENANT,
        MAINTENANT,
        masqueeLe);
  }
}
