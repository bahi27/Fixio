package fr.bahi27.domain.payment;

import fr.bahi27.domain.common.RegleMetierException;

/**
 * Part gardee par la plateforme, en pourcentage entier. Calcul en centimes et en entiers : la
 * division entiere arrondit la commission au centime inferieur, au profit de l'artisan. Le
 * pourcentage est au plus 99 : l'artisan recoit toujours au moins un centime.
 */
public record Commission(int pourcentage) {

  public static final int MAXIMUM = 99;

  public Commission {
    if (pourcentage < 0 || pourcentage > MAXIMUM) {
      throw new RegleMetierException("La commission est un pourcentage entier de 0 a 99");
    }
  }

  /** Commission sur un montant brut en centimes, arrondie au centime inferieur. */
  public long sur(long brutCentimes) {
    if (brutCentimes <= 0) {
      throw new RegleMetierException("Le montant d'un versement est positif");
    }
    return Math.multiplyExact(brutCentimes, pourcentage) / 100;
  }
}
