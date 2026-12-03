package fr.bahi27.application.request;

import fr.bahi27.domain.common.RegleMetierException;
import java.io.ByteArrayOutputStream;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/**
 * Nettoie un WebP sans le decoder : Java ne sait pas lire ce format. Le fichier est une suite de
 * blocs nommes ; seuls les blocs de pixels sont recopies, tous les autres (EXIF avec position GPS,
 * XMP, profil couleur, blocs inconnus) sont abandonnes.
 */
final class NettoyeurWebp {

  private static final int TAILLE_ENTETE = 12;
  private static final int TAILLE_ENTETE_BLOC = 8;
  private static final int INDICATEUR_TRANSPARENCE = 0x10;
  private static final int SIGNATURE_VP8L = 0x2F;
  private static final int SIGNATURE_VP8 = 0x2A019D;
  private static final int MASQUE_14_BITS = 0x3FFF;
  private static final int MASQUE_24_BITS = 0xFFFFFF;

  private final ByteBuffer source;
  private final ByteArrayOutputStream blocs = new ByteArrayOutputStream();
  private boolean pixelsTrouves;

  private NettoyeurWebp(byte[] contenu) {
    this.source = ByteBuffer.wrap(contenu).order(ByteOrder.LITTLE_ENDIAN);
  }

  static byte[] nettoyer(byte[] contenu) {
    try {
      return new NettoyeurWebp(contenu).reconstruire();
    } catch (BufferUnderflowException | IllegalArgumentException | IndexOutOfBoundsException e) {
      throw illisible();
    }
  }

  private byte[] reconstruire() {
    long tailleAnnoncee = source.getInt(4) & 0xFFFFFFFFL;
    if (tailleAnnoncee + TAILLE_ENTETE_BLOC > source.limit()) {
      throw illisible();
    }
    source.limit((int) tailleAnnoncee + TAILLE_ENTETE_BLOC).position(TAILLE_ENTETE);
    while (source.remaining() >= TAILLE_ENTETE_BLOC) {
      copierBloc();
    }
    if (!pixelsTrouves) {
      throw illisible();
    }
    ByteBuffer resultat =
        ByteBuffer.allocate(TAILLE_ENTETE + blocs.size()).order(ByteOrder.LITTLE_ENDIAN);
    resultat.put(texte("RIFF")).putInt(4 + blocs.size()).put(texte("WEBP"));
    return resultat.put(blocs.toByteArray()).array();
  }

  private void copierBloc() {
    byte[] nom = new byte[4];
    source.get(nom);
    int taille = source.getInt();
    if (taille < 0 || taille > source.remaining()) {
      throw illisible();
    }
    byte[] contenu = new byte[taille];
    source.get(contenu);
    if (taille % 2 == 1 && source.hasRemaining()) {
      source.get();
    }
    trier(nom, contenu);
  }

  private void trier(byte[] nom, byte[] contenu) {
    switch (new String(nom, StandardCharsets.US_ASCII)) {
      case "VP8X" -> ecrire(nom, enteteSansMetadonnees(contenu));
      case "ALPH" -> ecrire(nom, contenu);
      case "VP8 ", "VP8L" -> ecrirePixels(nom, contenu);
      case "ANIM", "ANMF" ->
          throw new RegleMetierException("Les images animées ne sont pas acceptées");
      default -> {
        // Bloc de metadonnees ou inconnu : abandonne.
      }
    }
  }

  private static byte[] enteteSansMetadonnees(byte[] entete) {
    ByteBuffer lecture = ByteBuffer.wrap(entete).order(ByteOrder.LITTLE_ENDIAN);
    long largeur = (lecture.getInt(4) & MASQUE_24_BITS) + 1L;
    long hauteur = (lecture.getInt(6) >>> 8) + 1L;
    NettoyeurImage.verifierDimensions(largeur, hauteur);
    ByteBuffer propre = ByteBuffer.allocate(10);
    propre.put((byte) (entete[0] & INDICATEUR_TRANSPARENCE));
    return propre.put(4, entete, 4, 6).array();
  }

  private void ecrirePixels(byte[] nom, byte[] pixels) {
    if (pixelsTrouves) {
      throw illisible();
    }
    ByteBuffer lecture = ByteBuffer.wrap(pixels).order(ByteOrder.LITTLE_ENDIAN);
    if (nom[3] == 'L') {
      verifierVp8l(lecture);
    } else {
      verifierVp8(lecture);
    }
    pixelsTrouves = true;
    ecrire(nom, pixels);
  }

  private static void verifierVp8l(ByteBuffer pixels) {
    int dimensions = pixels.getInt(1);
    if (pixels.get(0) != SIGNATURE_VP8L) {
      throw illisible();
    }
    NettoyeurImage.verifierDimensions(
        (dimensions & MASQUE_14_BITS) + 1L, (dimensions >>> 14 & MASQUE_14_BITS) + 1L);
  }

  private static void verifierVp8(ByteBuffer pixels) {
    if ((pixels.getInt(3) & MASQUE_24_BITS) != SIGNATURE_VP8) {
      throw illisible();
    }
    NettoyeurImage.verifierDimensions(
        pixels.getShort(6) & MASQUE_14_BITS, pixels.getShort(8) & MASQUE_14_BITS);
  }

  private void ecrire(byte[] nom, byte[] contenu) {
    ByteBuffer entete = ByteBuffer.allocate(TAILLE_ENTETE_BLOC).order(ByteOrder.LITTLE_ENDIAN);
    blocs.writeBytes(entete.put(nom).putInt(contenu.length).array());
    blocs.writeBytes(contenu);
    if (contenu.length % 2 == 1) {
      blocs.write(0);
    }
  }

  private static byte[] texte(String nom) {
    return nom.getBytes(StandardCharsets.US_ASCII);
  }

  private static RegleMetierException illisible() {
    return new RegleMetierException("L'image est illisible ou abîmée");
  }
}
