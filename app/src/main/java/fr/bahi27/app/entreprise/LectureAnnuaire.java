package fr.bahi27.app.entreprise;

import fr.bahi27.domain.catalog.ResultatAnnuaire;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Lit la reponse de {@code /search?q=<siret>} de l'API Annuaire des entreprises : l'etablissement
 * dont le SIRET correspond est actif ({@code etat_administratif} = "A") ou ferme ("F").
 */
final class LectureAnnuaire {

  private static final String ACTIF = "A";

  private LectureAnnuaire() {}

  static ResultatAnnuaire lire(ObjectMapper lecteur, String corps, String siret) {
    JsonNode racine = lecteur.readTree(corps);
    for (JsonNode entreprise : racine.path("results")) {
      for (JsonNode etablissement : entreprise.path("matching_etablissements")) {
        if (siret.equals(etablissement.path("siret").asString())) {
          return etat(etablissement);
        }
      }
    }
    return ResultatAnnuaire.INTROUVABLE;
  }

  private static ResultatAnnuaire etat(JsonNode etablissement) {
    String etat = etablissement.path("etat_administratif").asString();
    return ACTIF.equals(etat) ? ResultatAnnuaire.ACTIF : ResultatAnnuaire.FERME;
  }
}
