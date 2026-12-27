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

class DemandeTest {

  private static final Instant MAINTENANT = Instant.parse("2026-06-01T10:00:00Z");
  private static final Instant DANS_UNE_SEMAINE = MAINTENANT.plus(Duration.ofDays(7));
  private static final LieuDemande LIEU = new LieuDemande(8L, "75011", "Paris");
  private static final LieuDemande AUTRE_LIEU = new LieuDemande(4L, " 69001 ", " Lyon ");

  @Test
  void uneNouvelleDemandeEstEnBrouillonEtNettoyee() {
    Demande demande = demande("  Fuite sous l'evier  ", 10_000L, 20_000L);

    assertEquals(StatutDemande.BROUILLON, demande.getStatut());
    assertEquals("Fuite sous l'evier", demande.getTitre());
    assertEquals(MAINTENANT, demande.getCreeLe());
    assertFalse(demande.peutRecevoirOffre());
  }

  @Test
  void leBudgetMinimumPeutEgalerLeMaximum() {
    Demande demande = demande("Titre", 10_000L, 10_000L);

    assertEquals(10_000L, demande.getBudgetMaxCentimes());
  }

  @Test
  void leBudgetEstFacultatif() {
    Demande demande = demande("Titre", null, null);

    assertNull(demande.getBudgetMinCentimes());
    assertNull(demande.getBudgetMaxCentimes());
  }

  @Test
  void unBudgetMinimumSuperieurAuMaximumEstRefuse() {
    assertThrows(RegleMetierException.class, () -> demande("Titre", 20_000L, 10_000L));
  }

  @Test
  void unBudgetNulNegatifOuAMoitieDonneEstRefuse() {
    assertThrows(RegleMetierException.class, () -> demande("Titre", 0L, 10_000L));
    assertThrows(RegleMetierException.class, () -> demande("Titre", -5L, 10_000L));
    assertThrows(RegleMetierException.class, () -> demande("Titre", null, 10_000L));
    assertThrows(RegleMetierException.class, () -> demande("Titre", 10_000L, null));
  }

  @Test
  void unTitreVideOuTropLongEstRefuse() {
    assertThrows(RegleMetierException.class, () -> demande("   ", 1L, 2L));
    assertThrows(RegleMetierException.class, () -> demande(null, 1L, 2L));
    String titreTropLong = "a".repeat(Demande.LONGUEUR_MAX_TITRE + 1);
    assertThrows(RegleMetierException.class, () -> demande(titreTropLong, 1L, 2L));
  }

  @Test
  void uneDescriptionTropLongueEstRefusee() {
    String description = "a".repeat(Demande.LONGUEUR_MAX_DESCRIPTION + 1);

    assertThrows(
        RegleMetierException.class,
        () -> nouvelle(1L, LIEU, "Titre", description, NiveauUrgence.NORMALE, DANS_UNE_SEMAINE));
  }

  @Test
  void lesChampsObligatoiresSontExiges() {
    assertThrows(
        RegleMetierException.class,
        () -> nouvelle(null, LIEU, "Titre", "Desc", NiveauUrgence.NORMALE, DANS_UNE_SEMAINE));
    assertThrows(
        RegleMetierException.class,
        () -> nouvelle(1L, null, "Titre", "Desc", NiveauUrgence.NORMALE, DANS_UNE_SEMAINE));
    assertThrows(
        RegleMetierException.class,
        () -> nouvelle(1L, LIEU, "Titre", "Desc", null, DANS_UNE_SEMAINE));
    assertThrows(
        RegleMetierException.class,
        () -> nouvelle(1L, LIEU, "Titre", "Desc", NiveauUrgence.NORMALE, null));
  }

  @Test
  void uneDateSouhaiteePasseeEstRefusee() {
    assertThrows(
        RegleMetierException.class,
        () -> nouvelle(1L, LIEU, "Titre", "Desc", NiveauUrgence.NORMALE, MAINTENANT));
  }

  @Test
  void unBrouillonSeModifie() {
    Demande demande = demande("Titre", 1L, 2L);
    Instant plusTard = MAINTENANT.plusSeconds(60);

    demande.modifier(
        3L,
        AUTRE_LIEU,
        "Nouveau",
        "Autre",
        5L,
        6L,
        NiveauUrgence.URGENTE,
        DANS_UNE_SEMAINE,
        plusTard);

    assertEquals("Nouveau", demande.getTitre());
    assertEquals(3L, demande.getSpecialiteId());
    assertEquals(4L, demande.getAdresseId());
    assertEquals("Lyon", demande.getVille());
    assertEquals("69001", demande.getCodePostal());
    assertEquals(NiveauUrgence.URGENTE, demande.getUrgence());
    assertEquals(plusTard, demande.getModifieLe());
  }

  @Test
  void uneModificationAvecUneDatePasseeEstRefusee() {
    Demande demande = demande("Titre", 1L, 2L);

    assertThrows(
        RegleMetierException.class,
        () ->
            demande.modifier(
                3L,
                AUTRE_LIEU,
                "Titre",
                "Desc",
                5L,
                6L,
                NiveauUrgence.NORMALE,
                MAINTENANT,
                MAINTENANT));
  }

  @Test
  void uneDemandePublieeNeSeModifiePlus() {
    Demande demande = demande("Titre", 1L, 2L);
    demande.publier(MAINTENANT);

    assertThrows(
        RegleMetierException.class,
        () ->
            demande.modifier(
                3L,
                AUTRE_LIEU,
                "T",
                "D",
                5L,
                6L,
                NiveauUrgence.NORMALE,
                DANS_UNE_SEMAINE,
                MAINTENANT));
  }

  @Test
  void unBrouillonSePublieEtPeutRecevoirDesOffres() {
    Demande demande = demande("Titre", 1L, 2L);

    demande.publier(MAINTENANT.plusSeconds(1));

    assertEquals(StatutDemande.PUBLIEE, demande.getStatut());
    assertTrue(demande.peutRecevoirOffre());
  }

  @Test
  void unBrouillonDontLaDateEstPasseeNeSePubliePas() {
    Demande demande = demande("Titre", 1L, 2L);

    assertThrows(RegleMetierException.class, () -> demande.publier(DANS_UNE_SEMAINE));
  }

  @Test
  void uneDemandeNeSePubliePasDeuxFois() {
    Demande demande = demande("Titre", 1L, 2L);
    demande.publier(MAINTENANT);

    assertThrows(RegleMetierException.class, () -> demande.publier(MAINTENANT));
  }

  @Test
  void unBrouillonOuUneDemandePublieeSAnnule() {
    Demande brouillon = demande("Titre", 1L, 2L);
    Demande publiee = demande("Titre", 1L, 2L);
    publiee.publier(MAINTENANT);

    brouillon.annuler(MAINTENANT);
    publiee.annuler(MAINTENANT);

    assertEquals(StatutDemande.ANNULEE, brouillon.getStatut());
    assertEquals(StatutDemande.ANNULEE, publiee.getStatut());
  }

  @Test
  void uneDemandeAnnuleeOuAttribueeNeSAnnulePas() {
    Demande annulee = demande("Titre", 1L, 2L);
    annulee.annuler(MAINTENANT);
    Demande attribuee = demande("Titre", 1L, 2L);
    attribuee.publier(MAINTENANT);
    attribuee.attribuer(MAINTENANT);

    assertThrows(RegleMetierException.class, () -> annulee.annuler(MAINTENANT));
    assertThrows(RegleMetierException.class, () -> attribuee.annuler(MAINTENANT));
  }

  @Test
  void seuleUneDemandePublieeSAttribue() {
    Demande brouillon = demande("Titre", 1L, 2L);
    Demande publiee = demande("Titre", 1L, 2L);
    publiee.publier(MAINTENANT);

    publiee.attribuer(MAINTENANT);

    assertEquals(StatutDemande.ATTRIBUEE, publiee.getStatut());
    assertFalse(publiee.peutRecevoirOffre());
    assertThrows(RegleMetierException.class, () -> brouillon.attribuer(MAINTENANT));
    assertThrows(RegleMetierException.class, () -> publiee.attribuer(MAINTENANT));
  }

  @Test
  void seuleUneDemandeAttribueeSeTermineOuPerdSonArtisan() {
    Demande terminee = reconstituee(StatutDemande.ATTRIBUEE);
    Demande annulee = reconstituee(StatutDemande.ATTRIBUEE);

    terminee.terminer(MAINTENANT);
    annulee.annulerAttribution(MAINTENANT);

    assertEquals(StatutDemande.TERMINEE, terminee.getStatut());
    assertEquals(StatutDemande.ANNULEE, annulee.getStatut());
    for (StatutDemande statut : StatutDemande.values()) {
      if (statut != StatutDemande.ATTRIBUEE) {
        Demande demande = reconstituee(statut);
        assertThrows(RegleMetierException.class, () -> demande.terminer(MAINTENANT));
        assertThrows(RegleMetierException.class, () -> demande.annulerAttribution(MAINTENANT));
      }
    }
  }

  @Test
  void uneDemandeTermineeNeChangePlus() {
    Demande terminee = reconstituee(StatutDemande.TERMINEE);

    assertThrows(RegleMetierException.class, () -> terminee.publier(MAINTENANT));
    assertThrows(RegleMetierException.class, () -> terminee.annuler(MAINTENANT));
    assertThrows(RegleMetierException.class, () -> terminee.attribuer(MAINTENANT));
  }

  @Test
  void uneDemandeAppartientASonClient() {
    Demande demande = demande("Titre", 1L, 2L);

    assertTrue(demande.appartientA(42L));
    assertFalse(demande.appartientA(43L));
  }

  @Test
  void auPlusCinqPiecesJointesSurUnBrouillon() {
    Demande demande = demande("Titre", 1L, 2L);

    demande.verifierAjoutPieceJointe(Demande.NOMBRE_MAX_PIECES_JOINTES - 1);
    assertThrows(
        RegleMetierException.class,
        () -> demande.verifierAjoutPieceJointe(Demande.NOMBRE_MAX_PIECES_JOINTES));
  }

  @Test
  void lesPiecesJointesNeChangentPasHorsBrouillon() {
    Demande demande = demande("Titre", 1L, 2L);
    demande.publier(MAINTENANT);

    assertThrows(RegleMetierException.class, () -> demande.verifierAjoutPieceJointe(0));
    assertThrows(RegleMetierException.class, demande::verifierModificationPiecesJointes);
  }

  @Test
  void uneDemandeReconstitueeExigeUnClientEtUnStatut() {
    assertThrows(RegleMetierException.class, () -> reconstituee(null));
    assertThrows(
        RegleMetierException.class,
        () ->
            new Demande(
                null,
                7L,
                LIEU,
                "Titre",
                "Desc",
                1L,
                2L,
                NiveauUrgence.NORMALE,
                DANS_UNE_SEMAINE,
                MAINTENANT));
  }

  private Demande demande(String titre, Long budgetMin, Long budgetMax) {
    return new Demande(
        42L,
        7L,
        LIEU,
        titre,
        "Description",
        budgetMin,
        budgetMax,
        NiveauUrgence.NORMALE,
        DANS_UNE_SEMAINE,
        MAINTENANT);
  }

  private Demande nouvelle(
      Long specialiteId,
      LieuDemande lieu,
      String titre,
      String description,
      NiveauUrgence urgence,
      Instant date) {
    return new Demande(
        42L, specialiteId, lieu, titre, description, 1L, 2L, urgence, date, MAINTENANT);
  }

  private Demande reconstituee(StatutDemande statut) {
    return new Demande(
        1L,
        42L,
        7L,
        LIEU,
        "Titre",
        "Description",
        1L,
        2L,
        NiveauUrgence.NORMALE,
        DANS_UNE_SEMAINE,
        statut,
        MAINTENANT,
        MAINTENANT);
  }
}
