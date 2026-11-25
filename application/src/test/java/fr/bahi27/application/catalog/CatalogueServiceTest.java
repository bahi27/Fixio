package fr.bahi27.application.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.bahi27.domain.catalog.CategorieMetier;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CatalogueServiceTest {

  private FakeCategorieMetierRepository categorieRepository;
  private FakeSpecialiteRepository specialiteRepository;
  private CatalogueService catalogueService;

  @BeforeEach
  void preparer() {
    categorieRepository = new FakeCategorieMetierRepository();
    specialiteRepository = new FakeSpecialiteRepository();
    catalogueService = new CatalogueService(categorieRepository, specialiteRepository);
    categorieRepository.sauvegarder(new CategorieMetier("Plomberie", null));
    categorieRepository.sauvegarder(new CategorieMetier("Electricite", null));
    specialiteRepository.sauvegarder(new Specialite(1L, "Fuite d'eau", null));
    specialiteRepository.sauvegarder(new Specialite(1L, "Debouchage", null));
    specialiteRepository.sauvegarder(new Specialite(2L, "Tableau electrique", null));
  }

  @Test
  void liste_les_categories_par_page() {
    PageResultat<CategorieMetier> page = catalogueService.listerCategories(new PageRequete(0, 1));

    assertEquals(2, page.total());
    assertEquals(1, page.elements().size());
    assertEquals("Plomberie", page.elements().getFirst().getNom());
  }

  @Test
  void la_seconde_page_suit_la_premiere() {
    PageResultat<CategorieMetier> page = catalogueService.listerCategories(new PageRequete(1, 1));

    assertEquals(2, page.total());
    assertEquals("Electricite", page.elements().getFirst().getNom());
  }

  @Test
  void liste_toutes_les_specialites_sans_filtre() {
    PageResultat<Specialite> page =
        catalogueService.listerSpecialites(null, new PageRequete(0, 10));

    assertEquals(3, page.total());
  }

  @Test
  void filtre_les_specialites_par_categorie() {
    PageResultat<Specialite> page = catalogueService.listerSpecialites(1L, new PageRequete(0, 10));

    assertEquals(2, page.total());
    assertEquals(2, page.elements().size());
  }

  @Test
  void une_categorie_sans_specialite_renvoie_une_page_vide() {
    PageResultat<Specialite> page = catalogueService.listerSpecialites(99L, new PageRequete(0, 10));

    assertEquals(0, page.total());
    assertEquals(0, page.elements().size());
  }
}
