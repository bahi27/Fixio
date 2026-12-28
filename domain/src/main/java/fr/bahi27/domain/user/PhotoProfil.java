package fr.bahi27.domain.user;

import java.util.UUID;

/** Photo de profil deja controlee et nettoyee, rangee sous une cle aleatoire du stockage. */
public record PhotoProfil(String cleStockage, String typeMime, long tailleOctets) {

  private static final int LONGUEUR_VERSION = 8;

  public static PhotoProfil nouvelle(String typeMime, long tailleOctets) {
    return new PhotoProfil(UUID.randomUUID().toString(), typeMime, tailleOctets);
  }

  /** Change a chaque nouvelle photo : le navigateur ne garde pas l'ancienne a l'ecran. */
  public String version() {
    return cleStockage.substring(0, LONGUEUR_VERSION);
  }
}
