package fr.bahi27.application.request;

import java.awt.geom.AffineTransform;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Sens de prise de vue (1 a 8) note par l'appareil dans les donnees EXIF d'un JPEG. Il faut le lire
 * avant d'effacer ces donnees, sinon les photos de telephone s'affichent couchees.
 */
final class OrientationPhoto {

  private static final int NORMALE = 1;
  private static final int BLOC_EXIF = 0xFFE1;
  private static final int DEBUT_DES_PIXELS = 0xFFDA;
  private static final int SIGNATURE_EXIF = 0x45786966;
  private static final int TAILLE_SIGNATURE = 6;
  private static final int TAILLE_CHAMP = 12;
  private static final short CHAMP_ORIENTATION = 0x0112;
  private static final short PETIT_BOUTISTE = 0x4949;

  private OrientationPhoto() {}

  /** Donnees absentes ou abimees : l'image est gardee dans son sens d'origine. */
  static int lire(byte[] jpeg) {
    try {
      return chercherExif(ByteBuffer.wrap(jpeg));
    } catch (BufferUnderflowException | IllegalArgumentException | IndexOutOfBoundsException e) {
      return NORMALE;
    }
  }

  static boolean inverseLesCotes(int orientation) {
    return orientation >= 5;
  }

  static AffineTransform transformation(int orientation, int largeur, int hauteur) {
    return switch (orientation) {
      case 2 -> new AffineTransform(-1, 0, 0, 1, largeur, 0);
      case 3 -> new AffineTransform(-1, 0, 0, -1, largeur, hauteur);
      case 4 -> new AffineTransform(1, 0, 0, -1, 0, hauteur);
      case 5 -> new AffineTransform(0, 1, 1, 0, 0, 0);
      case 6 -> new AffineTransform(0, 1, -1, 0, hauteur, 0);
      case 7 -> new AffineTransform(0, -1, -1, 0, hauteur, largeur);
      case 8 -> new AffineTransform(0, -1, 1, 0, 0, largeur);
      default -> new AffineTransform();
    };
  }

  /** Un JPEG est une suite de blocs : marqueur, longueur (elle-meme comprise), contenu. */
  private static int chercherExif(ByteBuffer jpeg) {
    jpeg.position(2);
    while (true) {
      int marqueur = jpeg.getShort() & 0xFFFF;
      if (marqueur == DEBUT_DES_PIXELS) {
        return NORMALE;
      }
      int fin = jpeg.position() + (jpeg.getShort() & 0xFFFF);
      if (marqueur == BLOC_EXIF && jpeg.getInt(jpeg.position()) == SIGNATURE_EXIF) {
        jpeg.position(jpeg.position() + TAILLE_SIGNATURE);
        return lireChamps(jpeg.slice());
      }
      jpeg.position(fin);
    }
  }

  private static int lireChamps(ByteBuffer exif) {
    if (exif.getShort(0) == PETIT_BOUTISTE) {
      exif.order(ByteOrder.LITTLE_ENDIAN);
    }
    int debut = exif.getInt(4);
    int nombre = exif.getShort(debut) & 0xFFFF;
    for (int i = 0; i < nombre; i++) {
      int champ = debut + 2 + i * TAILLE_CHAMP;
      if (exif.getShort(champ) == CHAMP_ORIENTATION) {
        int orientation = exif.getShort(champ + 8);
        return orientation >= 1 && orientation <= 8 ? orientation : NORMALE;
      }
    }
    return NORMALE;
  }
}
