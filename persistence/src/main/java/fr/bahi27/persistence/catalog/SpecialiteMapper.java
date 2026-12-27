package fr.bahi27.persistence.catalog;

import fr.bahi27.domain.catalog.Specialite;

/** Conversion ecrite a la main entre l'entite JPA et l'objet du domaine. */
final class SpecialiteMapper {

  private SpecialiteMapper() {}

  static Specialite versDomaine(SpecialiteEntity entity) {
    return new Specialite(
        entity.getId(),
        entity.getCategorieId(),
        entity.getNom(),
        entity.getDescription(),
        entity.isGenerale(),
        entity.getCreeLe(),
        entity.getModifieLe());
  }

  static SpecialiteEntity versEntite(Specialite specialite) {
    return new SpecialiteEntity(
        specialite.getId(),
        specialite.getCategorieId(),
        specialite.getNom(),
        specialite.getDescription(),
        specialite.estGenerale(),
        specialite.getCreeLe(),
        specialite.getModifieLe());
  }
}
