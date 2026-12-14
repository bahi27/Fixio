package fr.bahi27.app.courriel;

import java.util.Locale;

/** Choix de l'adaptateur d'envoi des emails (variable BAHI27_COURRIEL_MODE). */
public enum ModeCourriel {
  /** Production : envoi par un serveur SMTP. */
  SMTP,
  /** Developpement seulement : l'email entier, lien compris, est ecrit dans les journaux. */
  JOURNAL,
  /** Aucun envoi (environnement sans serveur SMTP). */
  INACTIF;

  public static ModeCourriel lire(String valeur) {
    String nettoye = valeur == null ? "" : valeur.strip().toUpperCase(Locale.ROOT);
    for (ModeCourriel mode : values()) {
      if (mode.name().equals(nettoye)) {
        return mode;
      }
    }
    throw new IllegalArgumentException("BAHI27_COURRIEL_MODE accepte smtp, journal ou inactif");
  }
}
