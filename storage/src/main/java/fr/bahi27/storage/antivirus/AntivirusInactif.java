package fr.bahi27.storage.antivirus;

import fr.bahi27.domain.common.Antivirus;

/** Aucune analyse : choisi explicitement (BAHI27_ANTIVIRUS_MODE=inactif) ou par defaut. */
public class AntivirusInactif implements Antivirus {

  @Override
  public void verifier(byte[] contenu) {
    // Aucune analyse : les images sont tout de meme reconstruites et les PDF controles.
  }
}
