package fr.bahi27.application.request;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import javax.imageio.ImageIO;

/** Vraies images, avec ou sans donnees personnelles cachees dans leurs metadonnees. */
public final class ImagesDeTest {

  public static final String SECRET_GPS = "GPS 48.8584 2.2945";

  static final byte[] WEBP_AVEC_PERTE =
      Base64.getDecoder().decode("UklGRiQAAABXRUJQVlA4IBgAAAAwAQCdASoBAAEAAwA0JaQAA3AA/vuUAAA=");
  static final byte[] WEBP_SANS_PERTE =
      Base64.getDecoder().decode("UklGRhoAAABXRUJQVlA4TA0AAAAvAAAAEAcQERGIiP4HAA==");

  private ImagesDeTest() {}

  /** Moitie gauche rouge, moitie droite bleue : le sens de l'image se lit sur ses couleurs. */
  public static BufferedImage rougeEtBleu(int largeur, int hauteur) {
    BufferedImage image = new BufferedImage(largeur, hauteur, BufferedImage.TYPE_INT_RGB);
    for (int x = 0; x < largeur; x++) {
      for (int y = 0; y < hauteur; y++) {
        image.setRGB(x, y, (x < largeur / 2 ? Color.RED : Color.BLUE).getRGB());
      }
    }
    return image;
  }

  public static byte[] encoder(BufferedImage image, String format) {
    try {
      ByteArrayOutputStream sortie = new ByteArrayOutputStream();
      ImageIO.write(image, format, sortie);
      return sortie.toByteArray();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  public static byte[] png() {
    return encoder(rougeEtBleu(8, 4), "png");
  }

  public static BufferedImage decoder(byte[] image) throws IOException {
    return ImageIO.read(new ByteArrayInputStream(image));
  }

  /** JPEG dont le bloc EXIF porte une orientation et un texte de position. */
  public static byte[] jpegAvecExif(BufferedImage image, int orientation, ByteOrder ordre) {
    byte[] secret = SECRET_GPS.getBytes(StandardCharsets.US_ASCII);
    ByteBuffer exif = ByteBuffer.allocate(6 + 8 + 2 + 2 * 12 + 4 + secret.length);
    exif.put("Exif\0\0".getBytes(StandardCharsets.US_ASCII)).order(ordre);
    exif.putShort((short) (ordre == ByteOrder.LITTLE_ENDIAN ? 0x4949 : 0x4D4D));
    exif.putShort((short) 42).putInt(8).putShort((short) 2);
    exif.putShort((short) 0x010F).putShort((short) 2).putInt(secret.length).putInt(38);
    exif.putShort((short) 0x0112).putShort((short) 3).putInt(1);
    exif.putShort((short) orientation).putShort((short) 0).putInt(0).put(secret);
    byte[] jpeg = encoder(image, "jpg");
    ByteBuffer resultat = ByteBuffer.allocate(jpeg.length + 4 + exif.capacity());
    resultat.put(jpeg, 0, 2).putShort((short) 0xFFE1).putShort((short) (2 + exif.capacity()));
    return resultat.put(exif.array()).put(jpeg, 2, jpeg.length - 2).array();
  }

  /** WebP etendu : blocs VP8X, couleur, pixels, EXIF, XMP et un bloc inconnu. */
  static byte[] webpAvecMetadonnees() {
    byte[] secret = SECRET_GPS.getBytes(StandardCharsets.US_ASCII);
    byte[] entete = {0x2C, 0, 0, 0, 0, 0, 0, 0, 0, 0};
    byte[] pixels = new byte[0x18];
    System.arraycopy(WEBP_AVEC_PERTE, 20, pixels, 0, pixels.length);
    return webp(
        bloc("VP8X", entete),
        bloc("ICCP", secret),
        bloc("VP8 ", pixels),
        bloc("EXIF", secret),
        bloc("XMP ", secret),
        bloc("ZZZZ", new byte[] {1, 2, 3}));
  }

  static byte[] webp(byte[]... blocs) {
    ByteArrayOutputStream contenu = new ByteArrayOutputStream();
    for (byte[] bloc : blocs) {
      contenu.writeBytes(bloc);
    }
    return ByteBuffer.allocate(12 + contenu.size())
        .order(ByteOrder.LITTLE_ENDIAN)
        .put("RIFF".getBytes(StandardCharsets.US_ASCII))
        .putInt(4 + contenu.size())
        .put("WEBP".getBytes(StandardCharsets.US_ASCII))
        .put(contenu.toByteArray())
        .array();
  }

  static byte[] bloc(String nom, byte[] contenu) {
    return ByteBuffer.allocate(8 + contenu.length + contenu.length % 2)
        .order(ByteOrder.LITTLE_ENDIAN)
        .put(nom.getBytes(StandardCharsets.US_ASCII))
        .putInt(contenu.length)
        .put(contenu)
        .array();
  }
}
