package fr.bahi27.web.catalog;

import fr.bahi27.domain.catalog.ArtisanSpecialite;
import fr.bahi27.domain.catalog.MoyenPaiement;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.StatutVerification;
import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * Vue complete du profil artisan pour son proprietaire : elle contient le SIRET, donc elle n'est
 * jamais renvoyee par la recherche ni par une liste publique.
 */
public record ProfilArtisanReponse(
    Long id,
    String nomAffichage,
    String numeroSiret,
    String villeIntervention,
    String description,
    boolean disponible,
    StatutVerification statutVerification,
    String motifRefus,
    double noteMoyenne,
    int nombreAvis,
    List<SpecialiteArtisanReponse> specialites,
    Set<MoyenPaiement> moyensPaiement,
    Instant creeLe,
    Instant modifieLe) {

  public static ProfilArtisanReponse depuis(ProfilArtisan profil) {
    return new ProfilArtisanReponse(
        profil.getId(),
        profil.getNomAffichage(),
        profil.getNumeroSiret(),
        profil.getVilleIntervention(),
        profil.getDescription(),
        profil.estDisponible(),
        profil.getStatutVerification(),
        profil.getSuivi().motifRefus(),
        profil.getNoteMoyenne(),
        profil.getNombreAvis(),
        profil.getSpecialites().stream().map(SpecialiteArtisanReponse::depuis).toList(),
        profil.getMoyensPaiement(),
        profil.getCreeLe(),
        profil.getModifieLe());
  }

  /** Specialite proposee par l'artisan, avec son tarif indicatif en centimes. */
  public record SpecialiteArtisanReponse(
      Long specialiteId,
      Long tarifHoraireIndicatifCentimes,
      int anneesExperience,
      String precisionMetier) {

    public static SpecialiteArtisanReponse depuis(ArtisanSpecialite specialite) {
      return new SpecialiteArtisanReponse(
          specialite.getSpecialiteId(),
          specialite.getTarifHoraireIndicatifCentimes(),
          specialite.getAnneesExperience(),
          specialite.getPrecisionMetier());
    }
  }
}
