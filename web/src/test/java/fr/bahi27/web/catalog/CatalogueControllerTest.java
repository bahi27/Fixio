package fr.bahi27.web.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.application.catalog.CatalogueService;
import fr.bahi27.domain.catalog.CategorieMetier;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.web.common.FakeCategorieMetierRepository;
import fr.bahi27.web.common.FakeSpecialiteRepository;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.request.TransactionDirecte;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CatalogueControllerTest {

  private FakeCategorieMetierRepository categorieRepository;
  private FakeSpecialiteRepository specialiteRepository;
  private CatalogueController controller;

  @BeforeEach
  void preparer() {
    categorieRepository = new FakeCategorieMetierRepository();
    specialiteRepository = new FakeSpecialiteRepository();
    controller =
        new CatalogueController(
            new CatalogueService(
                categorieRepository, specialiteRepository, new TransactionDirecte()));
    categorieRepository.sauvegarder(new CategorieMetier("Plomberie", null));
    specialiteRepository.sauvegarder(new Specialite(1L, "Fuite d'eau", null));
    specialiteRepository.sauvegarder(new Specialite(1L, "Debouchage", null));
  }

  @Test
  void liste_les_categories_demandees() {
    PageReponse<CategorieReponse> reponse = controller.listerCategories(0, 10);

    assertEquals(1, reponse.total());
    assertEquals("Plomberie", reponse.elements().getFirst().nom());
  }

  @Test
  void liste_les_specialites_d_une_categorie() {
    PageReponse<SpecialiteReponse> reponse = controller.listerSpecialites(1L, 0, 10);

    assertEquals(2, reponse.total());
    assertEquals(1L, reponse.elements().getFirst().categorieId());
  }

  @Test
  void une_specialite_publique_n_expose_que_ces_champs() {
    List<String> champs =
        Arrays.stream(SpecialiteReponse.class.getRecordComponents())
            .map(RecordComponent::getName)
            .toList();

    assertEquals(List.of("id", "categorieId", "nom", "description", "generale"), champs);
  }

  @Test
  void signale_le_metier_general_d_une_categorie() {
    specialiteRepository.sauvegarder(
        Specialite.generaleDe(new CategorieMetier(1L, "Plomberie", null, null, null)));

    PageReponse<SpecialiteReponse> reponse = controller.listerSpecialites(1L, 0, 10);

    assertEquals(1, reponse.elements().stream().filter(SpecialiteReponse::generale).count());
  }

  @Test
  void refuse_une_page_trop_grande() {
    assertThrows(RegleMetierException.class, () -> controller.listerCategories(0, 51));
    assertThrows(RegleMetierException.class, () -> controller.listerSpecialites(null, 0, 51));
  }
}
