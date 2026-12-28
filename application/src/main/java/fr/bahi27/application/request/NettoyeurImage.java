package fr.bahi27.application.request;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.request.FormatImage;
import fr.bahi27.domain.request.PieceJointe;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.concurrent.Semaphore;
import java.util.function.UnaryOperator;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

/**
 * Reconstruit une image a partir de ses seuls pixels : position GPS, modele d'appareil et toute
 * donnee cachee dans le fichier d'origine disparaissent.
 */
public final class NettoyeurImage {

  /** Photo de 24 megapixels d'un telephone recent ; au-dela, l'image saturerait la memoire. */
  static final long PIXELS_MAX = 25_000_000L;

  /** Une photo tres compressee peut grossir au re-encodage : on baisse alors la qualite. */
  private static final float[] QUALITES_JPEG = {0.88f, 0.75f, 0.6f, 0.45f, 0.3f};

  /** Une image decodee occupe jusqu'a 100 Mo : deux traitements a la fois au plus. */
  private static final Semaphore TRAITEMENTS = new Semaphore(2);

  private NettoyeurImage() {}

  public static byte[] nettoyer(byte[] contenu, FormatImage format) {
    return traiter(contenu, format, UnaryOperator.identity());
  }

  /**
   * Nettoie et ramene le plus grand cote a la limite. Un WebP est nettoye mais garde sa taille :
   * Java ne sait pas decoder ce format.
   */
  public static byte[] reduire(byte[] contenu, FormatImage format, int coteMax) {
    return traiter(contenu, format, image -> reduire(image, coteMax));
  }

  private static byte[] traiter(
      byte[] contenu, FormatImage format, UnaryOperator<BufferedImage> retouche) {
    if (format == FormatImage.WEBP) {
      return NettoyeurWebp.nettoyer(contenu);
    }
    TRAITEMENTS.acquireUninterruptibly();
    try {
      int orientation = format == FormatImage.JPEG ? OrientationPhoto.lire(contenu) : 1;
      return ecrire(retouche.apply(redresser(decoder(contenu, format), orientation)), format);
    } catch (IOException | RuntimeException illisible) {
      if (illisible instanceof RegleMetierException regle) {
        throw regle;
      }
      throw new RegleMetierException("L'image est illisible ou abîmée");
    } finally {
      TRAITEMENTS.release();
    }
  }

  static void verifierDimensions(long largeur, long hauteur) {
    if (largeur < 1 || hauteur < 1) {
      throw new RegleMetierException("L'image est illisible ou abîmée");
    }
    if (largeur * hauteur > PIXELS_MAX) {
      throw new RegleMetierException("L'image ne peut pas dépasser 25 millions de pixels");
    }
  }

  /** Les dimensions annoncees sont controlees avant de reserver la memoire des pixels. */
  private static BufferedImage decoder(byte[] contenu, FormatImage format) throws IOException {
    ImageReader lecteur = ImageIO.getImageReadersByFormatName(format.name()).next();
    try (ImageInputStream flux =
        ImageIO.createImageInputStream(new ByteArrayInputStream(contenu))) {
      lecteur.setInput(flux, true, true);
      verifierDimensions(lecteur.getWidth(0), lecteur.getHeight(0));
      return lecteur.read(0);
    } finally {
      lecteur.dispose();
    }
  }

  /** Redessine en couleurs standard, dans le sens que l'appareil indiquait par l'orientation. */
  private static BufferedImage redresser(BufferedImage source, int orientation) {
    boolean couchee = OrientationPhoto.inverseLesCotes(orientation);
    int largeur = couchee ? source.getHeight() : source.getWidth();
    int hauteur = couchee ? source.getWidth() : source.getHeight();
    boolean transparente = source.getColorModel().hasAlpha();
    BufferedImage image =
        new BufferedImage(
            largeur,
            hauteur,
            transparente ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
    AffineTransform transformation =
        OrientationPhoto.transformation(orientation, source.getWidth(), source.getHeight());
    Graphics2D dessin = image.createGraphics();
    dessin.drawImage(source, transformation, null);
    dessin.dispose();
    return image;
  }

  private static BufferedImage reduire(BufferedImage source, int coteMax) {
    double rapport = (double) coteMax / Math.max(source.getWidth(), source.getHeight());
    if (rapport >= 1) {
      return source;
    }
    int largeur = Math.max(1, (int) Math.round(source.getWidth() * rapport));
    int hauteur = Math.max(1, (int) Math.round(source.getHeight() * rapport));
    BufferedImage image = new BufferedImage(largeur, hauteur, source.getType());
    Graphics2D dessin = image.createGraphics();
    // Lissage par moyenne : une photo reduite dix fois d'un coup serait sinon crenelee.
    Image lissee = source.getScaledInstance(largeur, hauteur, Image.SCALE_AREA_AVERAGING);
    dessin.drawImage(lissee, 0, 0, null);
    dessin.dispose();
    return image;
  }

  private static byte[] ecrire(BufferedImage image, FormatImage format) throws IOException {
    if (format != FormatImage.JPEG) {
      return ecrire(image, format, null);
    }
    byte[] jpeg = new byte[0];
    for (float qualite : QUALITES_JPEG) {
      jpeg = ecrire(image, format, qualite);
      if (jpeg.length <= PieceJointe.TAILLE_MAX_OCTETS) {
        return jpeg;
      }
    }
    return jpeg;
  }

  private static byte[] ecrire(BufferedImage image, FormatImage format, Float qualite)
      throws IOException {
    ImageWriter ecrivain = ImageIO.getImageWritersByFormatName(format.name()).next();
    ByteArrayOutputStream sortie = new ByteArrayOutputStream();
    try (ImageOutputStream flux = ImageIO.createImageOutputStream(sortie)) {
      ecrivain.setOutput(flux);
      ImageWriteParam reglages = ecrivain.getDefaultWriteParam();
      if (qualite != null) {
        reglages.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        reglages.setCompressionQuality(qualite);
      }
      ecrivain.write(null, new IIOImage(image, null, null), reglages);
    } finally {
      ecrivain.dispose();
    }
    return sortie.toByteArray();
  }
}
