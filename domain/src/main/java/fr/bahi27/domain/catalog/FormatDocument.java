package fr.bahi27.domain.catalog;

import fr.bahi27.domain.common.RegleMetierException;

/**
 * Formats acceptes pour un document de verification, reconnus par la signature des premiers octets
 * : l'extension et le type annonce par le navigateur sont ignores.
 */
public enum FormatDocument {
  JPEG("image/jpeg", new int[] {0xFF, 0xD8, 0xFF}),
  PNG("image/png", new int[] {0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A}),
  PDF("application/pdf", new int[] {'%', 'P', 'D', 'F', '-'});

  /** Nombre d'octets a lire pour reconnaitre tous les formats. */
  public static final int OCTETS_NECESSAIRES = 8;

  private final String typeMime;
  private final int[] signature;

  FormatDocument(String typeMime, int[] signature) {
    this.typeMime = typeMime;
    this.signature = signature;
  }

  public String getTypeMime() {
    return typeMime;
  }

  public boolean estUneImage() {
    return this != PDF;
  }

  public static FormatDocument detecter(byte[] debutFichier) {
    if (debutFichier != null) {
      for (FormatDocument format : values()) {
        if (format.commencePar(debutFichier)) {
          return format;
        }
      }
    }
    throw new RegleMetierException("Seuls les documents JPEG, PNG et PDF sont acceptes");
  }

  private boolean commencePar(byte[] octets) {
    if (octets.length < signature.length) {
      return false;
    }
    for (int i = 0; i < signature.length; i++) {
      if ((octets[i] & 0xFF) != signature[i]) {
        return false;
      }
    }
    return true;
  }
}
