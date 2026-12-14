package fr.bahi27.application.request;

import fr.bahi27.domain.common.Antivirus;
import fr.bahi27.domain.common.AntivirusIndisponibleException;
import fr.bahi27.domain.common.RegleMetierException;

/**
 * Faux antivirus : sain par defaut, peut declarer le prochain fichier infecte ou tomber en panne.
 */
public class FakeAntivirus implements Antivirus {

  private boolean infecte;
  private boolean enPanne;
  private int analyses;

  @Override
  public void verifier(byte[] contenu) {
    analyses++;
    if (enPanne) {
      throw new AntivirusIndisponibleException("clamd injoignable", null);
    }
    if (infecte) {
      throw new RegleMetierException(REFUSE);
    }
  }

  public void infecter() {
    infecte = true;
  }

  public void mettreEnPanne() {
    enPanne = true;
  }

  public int analyses() {
    return analyses;
  }
}
