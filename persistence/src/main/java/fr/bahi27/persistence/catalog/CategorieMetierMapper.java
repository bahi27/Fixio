package fr.bahi27.persistence.catalog;

import fr.bahi27.domain.catalog.CategorieMetier;

/** Conversion ecrite a la main entre l'entite JPA et l'objet du domaine. */
final class CategorieMetierMapper {

  private CategorieMetierMapper() {}

  static CategorieMetier versDomaine(CategorieMetierEntity entity) {
    return new CategorieMetier(
        entity.getId(),
        entity.getNom(),
        entity.getDescription(),
        entity.getCreeLe(),
        entity.getModifieLe());
  }

  static CategorieMetierEntity versEntite(CategorieMetier categorie) {
    return new CategorieMetierEntity(
        categorie.getId(),
        categorie.getNom(),
        categorie.getDescription(),
        categorie.getCreeLe(),
        categorie.getModifieLe());
  }
}
