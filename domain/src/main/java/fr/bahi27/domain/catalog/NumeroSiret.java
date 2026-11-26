package fr.bahi27.domain.catalog;

import fr.bahi27.domain.common.RegleMetierException;

/** Numero SIRET : exactement 14 chiffres et cle de Luhn valide. */
public final class NumeroSiret {

  private static final int LONGUEUR = 14;

  private NumeroSiret() {}

  public static String valider(String numeroSiret) {
    if (numeroSiret == null) {
      throw new RegleMetierException("Le numero SIRET est obligatoire");
    }
    String siret = numeroSiret.trim();
    if (siret.length() != LONGUEUR || !siret.matches("\\d{" + LONGUEUR + "}")) {
      throw new RegleMetierException("Le numero SIRET doit contenir exactement 14 chiffres");
    }
    if (!cleLuhnValide(siret)) {
      throw new RegleMetierException("Le numero SIRET n'est pas valide");
    }
    return siret;
  }

  private static boolean cleLuhnValide(String siret) {
    int somme = 0;
    for (int position = 0; position < siret.length(); position++) {
      int chiffre = siret.charAt(siret.length() - 1 - position) - '0';
      if (position % 2 == 1) {
        chiffre = chiffre * 2;
        if (chiffre > 9) {
          chiffre = chiffre - 9;
        }
      }
      somme = somme + chiffre;
    }
    return somme % 10 == 0;
  }
}
