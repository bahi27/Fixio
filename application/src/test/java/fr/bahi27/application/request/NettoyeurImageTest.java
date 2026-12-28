package fr.bahi27.application.request;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.request.FormatImage;
import fr.bahi27.domain.request.PieceJointe;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.Test;

class NettoyeurImageTest {

  @Test
  void un_jpeg_perd_ses_donnees_exif_et_garde_ses_pixels() throws IOException {
    byte[] photo =
        ImagesDeTest.jpegAvecExif(ImagesDeTest.rougeEtBleu(64, 32), 1, ByteOrder.BIG_ENDIAN);
    assertTrue(contientTexte(photo, ImagesDeTest.SECRET_GPS));

    byte[] propre = NettoyeurImage.nettoyer(photo, FormatImage.JPEG);

    assertFalse(contientTexte(propre, ImagesDeTest.SECRET_GPS));
    assertFalse(contientTexte(propre, "Exif"));
    BufferedImage image = ImagesDeTest.decoder(propre);
    assertEquals(64, image.getWidth());
    assertTrue(estRouge(image, 8, 16));
    assertFalse(estRouge(image, 56, 16));
  }

  @Test
  void reduire_ramene_le_plus_grand_cote_a_la_limite_sans_agrandir_une_petite_image()
      throws IOException {
    byte[] grande = ImagesDeTest.encoder(ImagesDeTest.rougeEtBleu(2000, 1000), "jpg");
    byte[] petite = ImagesDeTest.encoder(ImagesDeTest.rougeEtBleu(64, 32), "png");

    BufferedImage reduite =
        ImagesDeTest.decoder(NettoyeurImage.reduire(grande, FormatImage.JPEG, 512));
    BufferedImage gardee =
        ImagesDeTest.decoder(NettoyeurImage.reduire(petite, FormatImage.PNG, 512));

    assertEquals(512, reduite.getWidth());
    assertEquals(256, reduite.getHeight());
    assertTrue(estRouge(reduite, 60, 128));
    assertFalse(estRouge(reduite, 450, 128));
    assertEquals(64, gardee.getWidth());
  }

  /** Rouge a gauche, bleu a droite : la position du rouge apres nettoyage donne le sens. */
  @Test
  void les_huit_orientations_sont_appliquees_avant_d_etre_effacees() throws IOException {
    verifierOrientation(1, 64, 32, 8, 16);
    verifierOrientation(2, 64, 32, 56, 16);
    verifierOrientation(3, 64, 32, 56, 16);
    verifierOrientation(4, 64, 32, 8, 16);
    verifierOrientation(5, 32, 64, 16, 8);
    verifierOrientation(6, 32, 64, 16, 8);
    verifierOrientation(7, 32, 64, 16, 56);
    verifierOrientation(8, 32, 64, 16, 56);
    verifierOrientation(9, 64, 32, 8, 16);
  }

  /** Bruit compresse au plus fort : le re-encoder a la qualite habituelle depasserait 5 Mo. */
  @Test
  void une_photo_tres_compressee_reste_sous_la_taille_maximale() {
    BufferedImage bruit = new BufferedImage(3000, 2400, BufferedImage.TYPE_INT_RGB);
    Random hasard = new Random(1);
    for (int y = 0; y < bruit.getHeight(); y++) {
      for (int x = 0; x < bruit.getWidth(); x++) {
        bruit.setRGB(x, y, hasard.nextInt(0xFFFFFF));
      }
    }

    byte[] propre = NettoyeurImage.nettoyer(ImagesDeTest.encoder(bruit, "jpg"), FormatImage.JPEG);

    assertTrue(propre.length <= PieceJointe.TAILLE_MAX_OCTETS, "taille " + propre.length);
  }

  @Test
  void un_png_garde_sa_transparence() throws IOException {
    BufferedImage image = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB);
    image.setRGB(1, 1, Color.GREEN.getRGB());

    byte[] propre = NettoyeurImage.nettoyer(ImagesDeTest.encoder(image, "png"), FormatImage.PNG);

    BufferedImage relue = ImagesDeTest.decoder(propre);
    assertEquals(0, relue.getRGB(0, 0) >>> 24);
    assertEquals(Color.GREEN.getRGB(), relue.getRGB(1, 1));
  }

  @Test
  void une_fausse_image_ou_une_image_coupee_est_refusee() {
    byte[] png = ImagesDeTest.png();
    byte[] signatureSeule = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2};

    assertRefusee(Arrays.copyOf(png, 20), FormatImage.PNG);
    assertRefusee(signatureSeule, FormatImage.JPEG);
  }

  /** Quelques octets peuvent annoncer des milliards de pixels : refus avant de les allouer. */
  @Test
  void une_image_aux_dimensions_demesurees_est_refusee_sans_etre_decodee() {
    byte[] bombe = ImagesDeTest.png();
    ByteBuffer.wrap(bombe).putInt(16, 60_000).putInt(20, 60_000);

    assertRefusee(bombe, FormatImage.PNG);
    assertThrows(
        RegleMetierException.class, () -> NettoyeurImage.verifierDimensions(25_000_001L, 1));
    assertThrows(RegleMetierException.class, () -> NettoyeurImage.verifierDimensions(0, 5));
  }

  @Test
  void un_webp_simple_est_rendu_tel_quel() {
    assertArrayEquals(
        ImagesDeTest.WEBP_AVEC_PERTE,
        NettoyeurImage.nettoyer(ImagesDeTest.WEBP_AVEC_PERTE, FormatImage.WEBP));
    byte[] sansPerte = NettoyeurImage.nettoyer(ImagesDeTest.WEBP_SANS_PERTE, FormatImage.WEBP);
    assertTrue(contientTexte(sansPerte, "VP8L"));
  }

  @Test
  void un_webp_perd_exif_xmp_couleur_et_blocs_inconnus() {
    byte[] propre = NettoyeurImage.nettoyer(ImagesDeTest.webpAvecMetadonnees(), FormatImage.WEBP);

    assertFalse(contientTexte(propre, ImagesDeTest.SECRET_GPS));
    for (String bloc : new String[] {"EXIF", "XMP ", "ICCP", "ZZZZ"}) {
      assertFalse(contientTexte(propre, bloc), bloc);
    }
    assertTrue(contientTexte(propre, "VP8 "));
    assertEquals(0, propre[20], "les indicateurs de metadonnees sont remis a zero");
    assertEquals(
        propre.length - 8, ByteBuffer.wrap(propre).order(ByteOrder.LITTLE_ENDIAN).getInt(4));
  }

  @Test
  void un_webp_abime_anime_ou_demesure_est_refuse() {
    byte[] grand = {0, 0, 0, 0, -1, -1, -1, -1, -1, -1};
    byte[] lossless = {0x2F, -1, -1, -1, 0x0F, 0};

    assertRefusee(ImagesDeTest.webp(), FormatImage.WEBP);
    assertRefusee(Arrays.copyOf(ImagesDeTest.WEBP_AVEC_PERTE, 30), FormatImage.WEBP);
    assertRefusee(ImagesDeTest.webp(ImagesDeTest.bloc("VP8 ", new byte[12])), FormatImage.WEBP);
    assertRefusee(ImagesDeTest.webp(ImagesDeTest.bloc("VP8L", new byte[12])), FormatImage.WEBP);
    assertRefusee(ImagesDeTest.webp(ImagesDeTest.bloc("VP8L", lossless)), FormatImage.WEBP);
    assertRefusee(ImagesDeTest.webp(ImagesDeTest.bloc("VP8X", grand)), FormatImage.WEBP);
    assertRefusee(ImagesDeTest.webp(ImagesDeTest.bloc("ANIM", new byte[6])), FormatImage.WEBP);
  }

  private static void verifierOrientation(
      int orientation, int largeur, int hauteur, int rougeX, int rougeY) throws IOException {
    for (ByteOrder ordre : new ByteOrder[] {ByteOrder.BIG_ENDIAN, ByteOrder.LITTLE_ENDIAN}) {
      byte[] photo =
          ImagesDeTest.jpegAvecExif(ImagesDeTest.rougeEtBleu(64, 32), orientation, ordre);

      BufferedImage image = ImagesDeTest.decoder(NettoyeurImage.nettoyer(photo, FormatImage.JPEG));

      assertEquals(largeur, image.getWidth(), "orientation " + orientation);
      assertEquals(hauteur, image.getHeight(), "orientation " + orientation);
      assertTrue(estRouge(image, rougeX, rougeY), "orientation " + orientation);
      assertFalse(
          estRouge(image, largeur - 1 - rougeX, hauteur - 1 - rougeY),
          "orientation " + orientation);
    }
  }

  private static boolean estRouge(BufferedImage image, int x, int y) {
    Color couleur = new Color(image.getRGB(x, y));
    return couleur.getRed() > 200 && couleur.getBlue() < 60;
  }

  private static void assertRefusee(byte[] image, FormatImage format) {
    assertThrows(RegleMetierException.class, () -> NettoyeurImage.nettoyer(image, format));
  }

  private static boolean contientTexte(byte[] contenu, String texte) {
    return new String(contenu, StandardCharsets.ISO_8859_1).contains(texte);
  }
}
