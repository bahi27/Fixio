package fr.bahi27.web.catalog;

import fr.bahi27.domain.catalog.CategorieMetier;

/** Vue publique d'une categorie : aucune donnee interne. */
public record CategorieReponse(Long id, String nom, String description) {

  public static CategorieReponse depuis(CategorieMetier categorie) {
    return new CategorieReponse(categorie.getId(), categorie.getNom(), categorie.getDescription());
  }
}
