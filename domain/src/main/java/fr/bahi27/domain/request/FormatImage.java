package fr.bahi27.domain.request;

import fr.bahi27.domain.common.RegleMetierException;

/**
 * Formats d'image acceptes, reconnus par la signature des premiers octets du fichier.
 *
 * <p>L'extension et le type annonce par le navigateur sont ignores : ils sont choisis par
 * l'expediteur et ne prouvent rien sur le contenu.
 */
public enum FormatImage {
  JPEG("image/jpeg"),
  PNG("image/png"),
  WEBP("image/webp");

  /** Nombre d'octets a lire pour reconnaitre tous les formats (WebP en demande 12). */
  public static final int OCTETS_NECESSAIRES = 12;

  private static final int[] SIGNATURE_JPEG = {0xFF, 0xD8, 0xFF};
  private static final int[] SIGNATURE_PNG = {0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
  private static final int[] SIGNATURE_RIFF = {'R', 'I', 'F', 'F'};
  private static final int[] SIGNATURE_WEBP = {'W', 'E', 'B', 'P'};
  private static final int POSITION_WEBP = 8;

  private final String typeMime;

  FormatImage(String typeMime) {
    this.typeMime = typeMime;
  }

  public String getTypeMime() {
    return typeMime;
  }

  public static FormatImage detecter(byte[] debutFichier) {
    if (debutFichier != null) {
      if (commencePar(debutFichier, SIGNATURE_JPEG, 0)) {
        return JPEG;
      }
      if (commencePar(debutFichier, SIGNATURE_PNG, 0)) {
        return PNG;
      }
      if (commencePar(debutFichier, SIGNATURE_RIFF, 0)
          && commencePar(debutFichier, SIGNATURE_WEBP, POSITION_WEBP)) {
        return WEBP;
      }
    }
    throw new RegleMetierException("Seules les images JPEG, PNG et WebP sont acceptees");
  }

  private static boolean commencePar(byte[] octets, int[] signature, int position) {
    if (octets.length < position + signature.length) {
      return false;
    }
    for (int i = 0; i < signature.length; i++) {
      if ((octets[position + i] & 0xFF) != signature[i]) {
        return false;
      }
    }
    return true;
  }
}
