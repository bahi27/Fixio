package fr.bahi27.web.catalog;

import fr.bahi27.domain.catalog.Specialite;

/** Vue publique d'une specialite : aucune donnee interne. */
public record SpecialiteReponse(
    Long id, Long categorieId, String nom, String description, boolean generale) {

  public static SpecialiteReponse depuis(Specialite specialite) {
    return new SpecialiteReponse(
        specialite.getId(),
        specialite.getCategorieId(),
        specialite.getNom(),
        specialite.getDescription(),
        specialite.estGenerale());
  }
}
