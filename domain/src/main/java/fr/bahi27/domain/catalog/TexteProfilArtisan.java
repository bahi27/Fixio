package fr.bahi27.domain.catalog;

import fr.bahi27.domain.common.RegleMetierException;
import java.text.Normalizer;
import java.util.Locale;

/** Regles des textes d'un profil : nom public, ville, presentation, motif de refus. */
public final class TexteProfilArtisan {

  private TexteProfilArtisan() {}

  /**
   * Normalise une ville pour la recherche : minuscules, sans accents, espaces nettoyes.
   *
   * <p>La ville saisie reste intacte pour l'affichage ; seule cette forme est indexee.
   */
  public static String normaliserVille(String ville) {
    String sansAccents =
        Normalizer.normalize(exigerVille(ville), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    return sansAccents.toLowerCase(Locale.ROOT);
  }

  static String exigerNomAffichage(String nomAffichage) {
    if (nomAffichage == null || nomAffichage.isBlank()) {
      throw new RegleMetierException("Le nom d'affichage est obligatoire");
    }
    String nomNettoye = nomAffichage.trim().replaceAll("\\s+", " ");
    if (nomNettoye.length() < ProfilArtisan.LONGUEUR_MIN_NOM_AFFICHAGE) {
      throw new RegleMetierException(
          "Le nom d'affichage doit contenir au moins "
              + ProfilArtisan.LONGUEUR_MIN_NOM_AFFICHAGE
              + " caracteres");
    }
    if (nomNettoye.length() > ProfilArtisan.LONGUEUR_MAX_NOM_AFFICHAGE) {
      throw new RegleMetierException(
          "Le nom d'affichage ne peut pas depasser "
              + ProfilArtisan.LONGUEUR_MAX_NOM_AFFICHAGE
              + " caracteres");
    }
    return nomNettoye;
  }

  static String exigerVille(String ville) {
    if (ville == null || ville.isBlank()) {
      throw new RegleMetierException("La ville d'intervention est obligatoire");
    }
    String villeNettoyee = ville.trim().replaceAll("\\s+", " ");
    if (villeNettoyee.length() > ProfilArtisan.LONGUEUR_MAX_VILLE) {
      throw new RegleMetierException(
          "La ville d'intervention ne peut pas depasser "
              + ProfilArtisan.LONGUEUR_MAX_VILLE
              + " caracteres");
    }
    return villeNettoyee;
  }

  static String exigerMotif(String motif) {
    String nettoye = motif == null ? "" : motif.trim().replaceAll("\\s+", " ");
    if (nettoye.length() < ProfilArtisan.LONGUEUR_MIN_MOTIF
        || nettoye.length() > ProfilArtisan.LONGUEUR_MAX_MOTIF) {
      throw new RegleMetierException(
          "Le motif du refus doit contenir de "
              + ProfilArtisan.LONGUEUR_MIN_MOTIF
              + " a "
              + ProfilArtisan.LONGUEUR_MAX_MOTIF
              + " caracteres");
    }
    return nettoye;
  }

  static String normaliserDescription(String description) {
    if (description == null || description.isBlank()) {
      return null;
    }
    return description.trim();
  }
}
