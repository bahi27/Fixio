package fr.bahi27.web.catalog;

import fr.bahi27.application.catalog.ArtisanTrouve;

/** Specialite vue par un client : nom et tarif indicatif, rien d'autre. */
public record SpecialitePubliqueReponse(
    Long specialiteId, String nom, Long tarifHoraireIndicatifCentimes, int anneesExperience) {

  public static SpecialitePubliqueReponse depuis(ArtisanTrouve.SpecialiteTrouvee specialite) {
    return new SpecialitePubliqueReponse(
        specialite.specialiteId(),
        specialite.nom(),
        specialite.tarifHoraireIndicatifCentimes(),
        specialite.anneesExperience());
  }
}
