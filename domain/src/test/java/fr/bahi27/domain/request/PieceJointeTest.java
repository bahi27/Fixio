package fr.bahi27.domain.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PieceJointeTest {

  private static final Instant MAINTENANT = Instant.parse("2026-06-01T10:00:00Z");

  @Test
  void laCleEstUnUuidGenereEtLeTypeVientDuFormat() {
    PieceJointe premiere = piece("photo.png", FormatImage.PNG, 1000);
    PieceJointe seconde = piece("photo.png", FormatImage.PNG, 1000);

    UUID.fromString(premiere.getCleStockage());
    assertNotEquals(premiere.getCleStockage(), seconde.getCleStockage());
    assertEquals("image/png", premiere.getTypeMime());
    assertEquals("photo.png", premiere.getNomFichier());
    assertEquals(1000L, premiere.getTailleOctets());
    assertEquals(MAINTENANT, premiere.getCreeLe());
  }

  @Test
  void laTailleEstBorneeACinqMo() {
    assertEquals(
        PieceJointe.TAILLE_MAX_OCTETS,
        piece("a.jpg", FormatImage.JPEG, PieceJointe.TAILLE_MAX_OCTETS).getTailleOctets());
    assertThrows(
        RegleMetierException.class,
        () -> piece("a.jpg", FormatImage.JPEG, PieceJointe.TAILLE_MAX_OCTETS + 1));
    assertThrows(RegleMetierException.class, () -> piece("a.jpg", FormatImage.JPEG, 0));
    assertThrows(RegleMetierException.class, () -> PieceJointe.verifierTaille(null));
  }

  @Test
  void unFormatInconnuEstRefuse() {
    assertThrows(RegleMetierException.class, () -> piece("a.jpg", null, 10));
  }

  @Test
  void unePieceJointeExigeUneDemande() {
    assertThrows(
        RegleMetierException.class,
        () -> new PieceJointe(null, "a.png", FormatImage.PNG, 10, MAINTENANT));
  }

  @Test
  void leNomNeGardeQueLeDernierSegment() {
    assertEquals("passwd", PieceJointe.nettoyerNom("../../etc/passwd"));
    assertEquals("photo.jpg", PieceJointe.nettoyerNom("C:\\Users\\moi\\photo.jpg"));
  }

  @Test
  void leNomRemplaceLesCaracteresDangereux() {
    assertEquals(
        "_img src_x onerror_alert_1__.png",
        PieceJointe.nettoyerNom("<img src=x onerror=alert(1)>.png"));
    assertEquals("script_.png", PieceJointe.nettoyerNom("<script>alert(1)</script>.png"));
    assertEquals("a_b.png", PieceJointe.nettoyerNom("a\u0000b.png"));
    assertEquals("Évier cuisine.jpg", PieceJointe.nettoyerNom("Évier cuisine.jpg"));
  }

  @Test
  void leNomNeCommencePasParUnPoint() {
    assertEquals("htaccess", PieceJointe.nettoyerNom(".htaccess"));
    assertEquals("image", PieceJointe.nettoyerNom(".."));
  }

  @Test
  void unNomVideOuAbsentDevientImage() {
    assertEquals("image", PieceJointe.nettoyerNom(null));
    assertEquals("image", PieceJointe.nettoyerNom("   "));
    assertEquals("image", PieceJointe.nettoyerNom("dossier/"));
  }

  @Test
  void unNomTropLongGardeSaFin() {
    String nom = "a".repeat(200) + ".png";

    String nettoye = PieceJointe.nettoyerNom(nom);

    assertEquals(PieceJointe.LONGUEUR_MAX_NOM, nettoye.length());
    assertEquals(".png", nettoye.substring(nettoye.length() - 4));
  }

  private PieceJointe piece(String nom, FormatImage format, long taille) {
    return new PieceJointe(9L, nom, format, taille, MAINTENANT);
  }
}
