package fr.bahi27.domain.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class OffreTest {

  private static final Instant MAINTENANT = Instant.parse("2026-06-01T10:00:00Z");
  private static final Instant DANS_UNE_SEMAINE = MAINTENANT.plus(Duration.ofDays(7));

  @Test
  void uneNouvelleOffreEstEnAttente() {
    Offre offre = offre(50_000L, 4.5, DANS_UNE_SEMAINE);

    assertEquals(StatutOffre.EN_ATTENTE, offre.getStatut());
    assertTrue(offre.estEnAttente());
    assertEquals(MAINTENANT, offre.getCreeLe());
  }

  @Test
  void lePrixDoitEtreStrictementPositifEtPlafonne() {
    assertThrows(RegleMetierException.class, () -> offre(0L, 1.0, DANS_UNE_SEMAINE));
    assertThrows(RegleMetierException.class, () -> offre(-1L, 1.0, DANS_UNE_SEMAINE));
    assertThrows(RegleMetierException.class, () -> offre(null, 1.0, DANS_UNE_SEMAINE));
    assertThrows(
        RegleMetierException.class,
        () -> offre(Offre.PRIX_MAX_CENTIMES + 1, 1.0, DANS_UNE_SEMAINE));
    assertEquals(
        Offre.PRIX_MAX_CENTIMES,
        offre(Offre.PRIX_MAX_CENTIMES, 1.0, DANS_UNE_SEMAINE).getPrixProposeCentimes());
  }

  @Test
  void laDureeDoitEtreStrictementPositive() {
    assertThrows(RegleMetierException.class, () -> offre(1L, 0.0, DANS_UNE_SEMAINE));
    assertThrows(RegleMetierException.class, () -> offre(1L, -2.0, DANS_UNE_SEMAINE));
    assertThrows(RegleMetierException.class, () -> offre(1L, null, DANS_UNE_SEMAINE));
    assertThrows(RegleMetierException.class, () -> offre(1L, Double.NaN, DANS_UNE_SEMAINE));
    assertThrows(
        RegleMetierException.class, () -> offre(1L, Double.POSITIVE_INFINITY, DANS_UNE_SEMAINE));
  }

  @Test
  void lExpirationDoitEtreDansLeFuturEtAuPlusTrenteJours() {
    assertThrows(RegleMetierException.class, () -> offre(1L, 1.0, MAINTENANT));
    assertThrows(RegleMetierException.class, () -> offre(1L, 1.0, null));
    Instant limite = MAINTENANT.plus(Offre.VALIDITE_MAX);
    assertEquals(limite, offre(1L, 1.0, limite).getDateExpiration());
    assertThrows(RegleMetierException.class, () -> offre(1L, 1.0, limite.plusSeconds(1)));
  }

  @Test
  void laDescriptionEstFacultativeEtBornee() {
    Offre sansDescription = new Offre(1L, 2L, 100L, "   ", 1.0, DANS_UNE_SEMAINE, MAINTENANT);
    String tropLongue = "a".repeat(Offre.LONGUEUR_MAX_DESCRIPTION + 1);

    assertNull(sansDescription.getDescription());
    assertThrows(
        RegleMetierException.class,
        () -> new Offre(1L, 2L, 100L, tropLongue, 1.0, DANS_UNE_SEMAINE, MAINTENANT));
  }

  @Test
  void uneOffreExigeUneDemandeEtUnArtisan() {
    assertThrows(
        RegleMetierException.class,
        () -> new Offre(null, 2L, 100L, null, 1.0, DANS_UNE_SEMAINE, MAINTENANT));
    assertThrows(
        RegleMetierException.class,
        () -> new Offre(1L, null, 100L, null, 1.0, DANS_UNE_SEMAINE, MAINTENANT));
  }

  @Test
  void uneOffreEnAttenteSeModifie() {
    Offre offre = offre(100L, 1.0, DANS_UNE_SEMAINE);
    Instant plusTard = MAINTENANT.plusSeconds(60);

    offre.modifier(200L, "Nouveau", 2.0, DANS_UNE_SEMAINE, plusTard);

    assertEquals(200L, offre.getPrixProposeCentimes());
    assertEquals("Nouveau", offre.getDescription());
    assertEquals(plusTard, offre.getModifieLe());
  }

  @Test
  void uneModificationRespecteLesMemesRegles() {
    Offre offre = offre(100L, 1.0, DANS_UNE_SEMAINE);

    assertThrows(
        RegleMetierException.class,
        () -> offre.modifier(0L, null, 1.0, DANS_UNE_SEMAINE, MAINTENANT));
    assertThrows(
        RegleMetierException.class, () -> offre.modifier(100L, null, 1.0, MAINTENANT, MAINTENANT));
  }

  @Test
  void uneOffreQuiNEstPlusEnAttenteNeSeModifiePlus() {
    Offre offre = offre(100L, 1.0, DANS_UNE_SEMAINE);
    offre.retirer(MAINTENANT);

    assertEquals(StatutOffre.RETIREE, offre.getStatut());
    assertThrows(
        RegleMetierException.class,
        () -> offre.modifier(200L, null, 1.0, DANS_UNE_SEMAINE, MAINTENANT));
    assertThrows(RegleMetierException.class, () -> offre.retirer(MAINTENANT));
    assertThrows(RegleMetierException.class, () -> offre.accepter(MAINTENANT));
    assertThrows(RegleMetierException.class, () -> offre.refuser(MAINTENANT));
  }

  @Test
  void uneOffreEnAttenteNonExpireeSAccepte() {
    Offre offre = offre(100L, 1.0, DANS_UNE_SEMAINE);

    offre.accepter(MAINTENANT);

    assertEquals(StatutOffre.ACCEPTEE, offre.getStatut());
    assertThrows(RegleMetierException.class, () -> offre.accepter(MAINTENANT));
  }

  @Test
  void uneOffreExpireeNeSAcceptePas() {
    Offre offre = offre(100L, 1.0, DANS_UNE_SEMAINE);

    assertThrows(RegleMetierException.class, () -> offre.accepter(DANS_UNE_SEMAINE));
    assertEquals(StatutOffre.EN_ATTENTE, offre.getStatut());
  }

  @Test
  void uneOffreEnAttenteSeRefuse() {
    Offre offre = offre(100L, 1.0, DANS_UNE_SEMAINE);

    offre.refuser(MAINTENANT);

    assertEquals(StatutOffre.REFUSEE, offre.getStatut());
    assertFalse(offre.estEnAttente());
  }

  @Test
  void uneOffreExpireeParLaTachePlanifiee() {
    Offre offre = offre(100L, 1.0, DANS_UNE_SEMAINE);

    assertThrows(RegleMetierException.class, () -> offre.expirer(MAINTENANT));
    assertFalse(offre.estExpiree(MAINTENANT));

    offre.expirer(DANS_UNE_SEMAINE);

    assertEquals(StatutOffre.EXPIREE, offre.getStatut());
    assertThrows(RegleMetierException.class, () -> offre.expirer(DANS_UNE_SEMAINE));
  }

  @Test
  void uneOffreReconstitueeExigeUnStatut() {
    assertThrows(
        RegleMetierException.class,
        () ->
            new Offre(1L, 2L, 3L, 100L, null, 1.0, DANS_UNE_SEMAINE, null, MAINTENANT, MAINTENANT));
  }

  @Test
  void uneOffreReconstitueeGardeUneExpirationPassee() {
    Offre offre =
        new Offre(
            1L,
            2L,
            3L,
            100L,
            null,
            1.0,
            MAINTENANT.minusSeconds(1),
            StatutOffre.EN_ATTENTE,
            MAINTENANT,
            MAINTENANT);

    assertTrue(offre.estExpiree(MAINTENANT));
    assertEquals(3L, offre.getArtisanId());
    assertEquals(2L, offre.getDemandeId());
  }

  private Offre offre(Long prix, Double duree, Instant expiration) {
    return new Offre(1L, 2L, prix, "Description", duree, expiration, MAINTENANT);
  }
}
