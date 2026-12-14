package fr.bahi27.domain.messaging;

import java.util.regex.Pattern;

/**
 * Repere une adresse email ou un numero de telephone dans un texte libre. Volontairement large :
 * neuf chiffres ou plus, separes ou non par des espaces, points, tirets ou parentheses, et toute
 * forme x@y.z. Les coordonnees ne se partagent que par la fiche de la mission.
 */
public final class DetecteurCoordonnees {

  private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
  private static final Pattern TELEPHONE = Pattern.compile("\\d(?:[\\s.\\-()]*\\d){8,}");

  private DetecteurCoordonnees() {}

  public static boolean contientCoordonnees(String texte) {
    return texte != null && (EMAIL.matcher(texte).find() || TELEPHONE.matcher(texte).find());
  }
}
