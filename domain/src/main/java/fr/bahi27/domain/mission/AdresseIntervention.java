package fr.bahi27.domain.mission;

import fr.bahi27.domain.common.RegleMetierException;

/**
 * Adresse complete copiee a la creation de la mission : elle ne suit plus les changements faits par
 * le client dans ses adresses.
 */
public record AdresseIntervention(String rue, String codePostal, String ville, String pays) {

  public AdresseIntervention {
    exigerTexte(rue, "La rue");
    exigerTexte(codePostal, "Le code postal");
    exigerTexte(ville, "La ville");
    exigerTexte(pays, "Le pays");
  }

  private static void exigerTexte(String texte, String nomChamp) {
    if (texte == null || texte.isBlank()) {
      throw new RegleMetierException(nomChamp + " de l'intervention est obligatoire");
    }
  }
}
