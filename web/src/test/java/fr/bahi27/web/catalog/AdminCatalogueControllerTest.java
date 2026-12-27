package fr.bahi27.web.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.application.catalog.CatalogueService;
import fr.bahi27.domain.catalog.CategorieMetier;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.web.common.FakeCategorieMetierRepository;
import fr.bahi27.web.common.FakeSpecialiteRepository;
import fr.bahi27.web.request.TransactionDirecte;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AdminCatalogueControllerTest {

  private FakeCategorieMetierRepository categorieRepository;
  private FakeSpecialiteRepository specialiteRepository;
  private AdminCatalogueController controller;
  private Long plomberieId;

  @BeforeEach
  void preparer() {
    categorieRepository = new FakeCategorieMetierRepository();
    specialiteRepository = new FakeSpecialiteRepository();
    controller =
        new AdminCatalogueController(
            new CatalogueService(
                categorieRepository, specialiteRepository, new TransactionDirecte()));
    plomberieId = categorieRepository.sauvegarder(new CategorieMetier("Plomberie", null)).getId();
  }

  @Test
  void cree_une_categorie() {
    CategorieReponse reponse = controller.creerCategorie(new CategorieRequete("Serrurerie", null));

    assertEquals("Serrurerie", reponse.nom());
    assertEquals(2, categorieRepository.nombre());
  }

  @Test
  void refuse_une_categorie_en_double() {
    assertThrows(
        RegleMetierException.class,
        () -> controller.creerCategorie(new CategorieRequete("Plomberie", null)));
  }

  @Test
  void modifie_une_categorie() {
    CategorieReponse reponse =
        controller.modifierCategorie(plomberieId, new CategorieRequete("Plomberie", "Precision"));

    assertEquals("Precision", reponse.description());
  }

  @Test
  void cree_puis_modifie_une_specialite() {
    SpecialiteReponse creee =
        controller.creerSpecialite(new CreationSpecialiteRequete(plomberieId, "Fuite", null));
    SpecialiteReponse modifiee =
        controller.modifierSpecialite(
            creee.id(), new ModificationSpecialiteRequete("Fuite d'eau", "Urgence"));

    assertEquals("Fuite d'eau", modifiee.nom());
    assertEquals("Urgence", modifiee.description());
    assertEquals(plomberieId, modifiee.categorieId());
  }

  @Test
  void refuse_une_specialite_en_double_dans_la_categorie() {
    controller.creerSpecialite(new CreationSpecialiteRequete(plomberieId, "Fuite", null));

    assertThrows(
        RegleMetierException.class,
        () ->
            controller.creerSpecialite(new CreationSpecialiteRequete(plomberieId, "Fuite", null)));
  }
}
