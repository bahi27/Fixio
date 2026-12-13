package fr.bahi27.app.configuration;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/** Liste blanche des origines web : adresses exactes, jamais de joker. */
public final class OriginesAutorisees {

  // http n'est admis que sur la machine locale ; partout ailleurs les echanges sont chiffres.
  private static final Pattern ORIGINE_SURE =
      Pattern.compile("https://[A-Za-z0-9.-]+(:\\d+)?|http://(localhost|127\\.0\\.0\\.1)(:\\d+)?");

  private OriginesAutorisees() {}

  public static List<String> lire(String valeur) {
    return Arrays.stream(valeur.split(","))
        .map(String::trim)
        .filter(origine -> !origine.isEmpty())
        .toList();
  }

  /** Une liste vide est signalee ailleurs, comme variable manquante. */
  static boolean sontSures(String valeur) {
    return lire(valeur).stream().allMatch(origine -> ORIGINE_SURE.matcher(origine).matches());
  }
}
