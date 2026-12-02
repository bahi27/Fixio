package fr.bahi27.web.mission;

import fr.bahi27.domain.mission.AdresseIntervention;
import fr.bahi27.domain.mission.Mission;

/** Adresse complete d'une mission, montree seulement tant qu'elle est PLANIFIEE ou EN_COURS. */
public record AdresseMissionReponse(String rue, String codePostal, String ville, String pays) {

  /** Null quand la mission est terminee ou annulee : il ne reste que la ville du resume. */
  static AdresseMissionReponse depuis(Mission mission) {
    if (!mission.estActive()) {
      return null;
    }
    AdresseIntervention adresse = mission.getAdresse();
    return new AdresseMissionReponse(
        adresse.rue(), adresse.codePostal(), adresse.ville(), adresse.pays());
  }
}
