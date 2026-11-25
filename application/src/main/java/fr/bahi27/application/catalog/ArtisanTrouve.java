package fr.bahi27.application.catalog;

import java.util.List;

/** Vue publique d'un artisan trouve : ni SIRET, ni email, ni telephone, ni adresse. */
public record ArtisanTrouve(
    Long id,
    String nomAffichage,
    String villeIntervention,
    String description,
    double noteMoyenne,
    int nombreAvis,
    List<SpecialiteTrouvee> specialites) {

  /** Specialite proposee par l'artisan, avec son tarif indicatif en centimes. */
  public record SpecialiteTrouvee(
      Long specialiteId, String nom, Long tarifHoraireIndicatifCentimes, int anneesExperience) {}
}
