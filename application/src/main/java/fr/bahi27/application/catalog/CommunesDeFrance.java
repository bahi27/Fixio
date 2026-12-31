package fr.bahi27.application.catalog;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Distance approximative entre la ville d'un artisan et les codes postaux, d'apres communes.csv
 * (code postal;nom;latitude;longitude, source geo.api.gouv.fr, decision 017).
 */
final class CommunesDeFrance {

  static final int DISTANCE_MAX_KM = 100;
  private static final double KM_PAR_DEGRE = 111;
  private static final List<Commune> COMMUNES = lire();

  private record Commune(String codePostal, String nom, double latitude, double longitude) {}

  private CommunesDeFrance() {}

  /**
   * Codes postaux a plus de 100 km de la ville. Vide si la ville est inconnue : une faute de frappe
   * ne doit pas cacher les demandes. Plusieurs villes du meme nom : proche de l'une d'elles suffit.
   */
  static Set<String> codesPostauxTropLoin(String ville) {
    String nom = simplifier(ville);
    List<Commune> departs = COMMUNES.stream().filter(c -> c.nom().equals(nom)).toList();
    if (departs.isEmpty()) {
      return Set.of();
    }
    Set<String> proches = new HashSet<>();
    Set<String> tropLoin = new HashSet<>();
    for (Commune commune : COMMUNES) {
      boolean proche = departs.stream().anyMatch(d -> distanceKm(d, commune) <= DISTANCE_MAX_KM);
      (proche ? proches : tropLoin).add(commune.codePostal());
    }
    tropLoin.removeAll(proches);
    return tropLoin;
  }

  /** A cette echelle, la Terre est consideree plate : l'erreur est negligeable. */
  private static double distanceKm(Commune a, Commune b) {
    double nordSud = (a.latitude() - b.latitude()) * KM_PAR_DEGRE;
    double estOuest =
        (a.longitude() - b.longitude())
            * KM_PAR_DEGRE
            * Math.cos(Math.toRadians((a.latitude() + b.latitude()) / 2));
    return Math.hypot(nordSud, estOuest);
  }

  /** « St Étienne », « SAINT-ETIENNE » et « Paris 8e » donnent le nom de la commune. */
  private static String simplifier(String nom) {
    return Normalizer.normalize(nom, Normalizer.Form.NFD)
        .replaceAll("\\p{M}", "")
        .toLowerCase(Locale.ROOT)
        .replace("œ", "oe")
        .replaceAll("\\w*\\d\\w*", " ")
        .replaceAll("[^a-z]+", " ")
        .replaceAll("\\bst\\b", "saint")
        .replaceAll("\\bste\\b", "sainte")
        .trim();
  }

  private static List<Commune> lire() {
    try (InputStream fichier = CommunesDeFrance.class.getResourceAsStream("communes.csv")) {
      return new String(fichier.readAllBytes(), StandardCharsets.UTF_8)
          .lines()
          .map(ligne -> ligne.split(";"))
          .map(
              c ->
                  new Commune(
                      c[0], simplifier(c[1]), Double.parseDouble(c[2]), Double.parseDouble(c[3])))
          .toList();
    } catch (IOException erreur) {
      throw new UncheckedIOException(erreur);
    }
  }
}
