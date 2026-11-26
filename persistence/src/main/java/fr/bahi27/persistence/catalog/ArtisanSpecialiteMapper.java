package fr.bahi27.persistence.catalog;

import fr.bahi27.domain.catalog.ArtisanSpecialite;

/** Conversion ecrite a la main entre l'entite JPA et l'objet du domaine. */
final class ArtisanSpecialiteMapper {

  private ArtisanSpecialiteMapper() {}

  static ArtisanSpecialite versDomaine(ArtisanSpecialiteEntity entity) {
    return new ArtisanSpecialite(
        entity.getId(),
        entity.getSpecialiteId(),
        entity.getTarifHoraireIndicatifCentimes(),
        entity.getAnneesExperience(),
        entity.getCreeLe(),
        entity.getModifieLe());
  }

  static ArtisanSpecialiteEntity versEntite(ArtisanSpecialite specialite, Long profilArtisanId) {
    return new ArtisanSpecialiteEntity(
        specialite.getId(),
        profilArtisanId,
        specialite.getSpecialiteId(),
        specialite.getTarifHoraireIndicatifCentimes(),
        specialite.getAnneesExperience(),
        specialite.getCreeLe(),
        specialite.getModifieLe());
  }
}
