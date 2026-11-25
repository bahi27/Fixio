package fr.bahi27.application.catalog;

import fr.bahi27.domain.catalog.CategorieMetier;
import fr.bahi27.domain.catalog.CategorieMetierRepository;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.catalog.SpecialiteRepository;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;

/** Lecture du catalogue : categories et specialites consultables par tous. */
public class CatalogueService {

  private final CategorieMetierRepository categorieRepository;
  private final SpecialiteRepository specialiteRepository;

  public CatalogueService(
      CategorieMetierRepository categorieRepository, SpecialiteRepository specialiteRepository) {
    this.categorieRepository = categorieRepository;
    this.specialiteRepository = specialiteRepository;
  }

  public PageResultat<CategorieMetier> listerCategories(PageRequete page) {
    return categorieRepository.trouverTous(page);
  }

  /** Sans categorie demandee, toutes les specialites sont listees. */
  public PageResultat<Specialite> listerSpecialites(Long categorieId, PageRequete page) {
    if (categorieId == null) {
      return specialiteRepository.trouverTous(page);
    }
    return specialiteRepository.trouverParCategorie(categorieId, page);
  }
}
