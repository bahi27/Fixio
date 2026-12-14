package fr.bahi27.app.paiement;

import java.util.Locale;

public enum ModePaiement {
  /** Defaut : aucun paiement en ligne, les missions se deroulent comme avant la phase 11. */
  INACTIF,
  /** Stripe : cles obligatoires ; une cle live exige en plus BAHI27_STRIPE_LIVE=true. */
  STRIPE,
  /** Developpement seulement : paiement accepte sans prestataire. */
  SIMULATION;

  public static ModePaiement lire(String valeur) {
    String nettoye = valeur == null ? "" : valeur.strip().toUpperCase(Locale.ROOT);
    for (ModePaiement mode : values()) {
      if (mode.name().equals(nettoye)) {
        return mode;
      }
    }
    throw new IllegalArgumentException(
        "BAHI27_PAIEMENT_MODE accepte inactif, stripe ou simulation");
  }
}
