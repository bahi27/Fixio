package fr.bahi27.domain.common;

/**
 * Nom d'origine d'un fichier envoye, nettoye pour l'affichage seulement : il n'entre jamais dans un
 * chemin, le fichier est range sous une cle generee par le serveur.
 */
public final class NomFichier {

  public static final int LONGUEUR_MAX = 100;

  private NomFichier() {}

  /**
   * Garde le dernier segment du nom et remplace tout caractere hors lettres, chiffres, espace,
   * point, tiret et souligne : le nom est affiche, il ne doit rien pouvoir injecter.
   */
  public static String nettoyer(String nomOrigine, String nomParDefaut) {
    if (nomOrigine == null) {
      return nomParDefaut;
    }
    String dernierSegment = nomOrigine.substring(dernierSeparateur(nomOrigine) + 1);
    StringBuilder nom = new StringBuilder();
    for (char caractere : dernierSegment.toCharArray()) {
      nom.append(estAutorise(caractere) ? caractere : '_');
    }
    String nomNettoye = retirerPointsDeTete(nom.toString().trim());
    if (nomNettoye.isEmpty()) {
      return nomParDefaut;
    }
    if (nomNettoye.length() > LONGUEUR_MAX) {
      return nomNettoye.substring(nomNettoye.length() - LONGUEUR_MAX);
    }
    return nomNettoye;
  }

  private static int dernierSeparateur(String nom) {
    return Math.max(nom.lastIndexOf('/'), nom.lastIndexOf('\\'));
  }

  private static boolean estAutorise(char caractere) {
    return Character.isLetterOrDigit(caractere)
        || caractere == ' '
        || caractere == '.'
        || caractere == '-'
        || caractere == '_';
  }

  private static String retirerPointsDeTete(String nom) {
    int debut = 0;
    while (debut < nom.length() && nom.charAt(debut) == '.') {
      debut++;
    }
    return nom.substring(debut).trim();
  }
}
