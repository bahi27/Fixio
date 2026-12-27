package fr.bahi27.application.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.request.TransactionDirecte;
import fr.bahi27.domain.catalog.CategorieMetier;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import java.util.List;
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
    catalogueService =
        new CatalogueService(categorieRepository, specialiteRepository, new TransactionDirecte());
    categorieRepository.sauvegarder(new CategorieMetier("Plomberie", null));
    categorieRepository.sauvegarder(new CategorieMetier("Electricite", null));
    specialiteRepository.sauvegarder(new Specialite(1L, "Fuite d'eau", null));
    specialiteRepository.sauvegarder(new Specialite(1L, "Debouchage", null));
    specialiteRepository.sauvegarder(new Specialite(2L, "Tableau electrique", null));
  }

  @Test
  void creer_une_specialite_dans_une_categorie_inconnue_est_une_erreur_400() {
    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () -> catalogueService.creerSpecialite(999L, "Nouvelle", null));
    assertEquals("Categorie introuvable", erreur.getMessage());
  }

  @Test
  void une_specialite_existante_est_acceptee_et_une_inconnue_refusee() {
    catalogueService.verifierSpecialiteExiste(1L);

    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class, () -> catalogueService.verifierSpecialiteExiste(999L));
    assertEquals("Specialite introuvable", erreur.getMessage());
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

  @Test
  void cree_une_categorie() {
    CategorieMetier creee = catalogueService.creerCategorie("Serrurerie", "Ouverture de porte");

    assertEquals("Serrurerie", creee.getNom());
    assertEquals(3, categorieRepository.toutes().size());
  }

  @Test
  void une_nouvelle_categorie_recoit_son_metier_general() {
    CategorieMetier creee = catalogueService.creerCategorie("Serrurerie", null);

    List<Specialite> siennes = specialiteRepository.trouverParCategories(List.of(creee.getId()));

    assertEquals(1, siennes.size());
    assertEquals("Serrurerie", siennes.getFirst().getNom());
    assertTrue(siennes.getFirst().estGenerale());
  }

  @Test
  void refuse_une_categorie_qui_porte_deja_ce_nom() {
    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () -> catalogueService.creerCategorie(" Plomberie ", "Doublon"));

    assertEquals("Une categorie porte deja ce nom", erreur.getMessage());
  }

  @Test
  void modifie_une_categorie() {
    CategorieMetier modifiee =
        catalogueService.modifierCategorie(1L, "Plomberie et chauffage", "Nouveau libelle");

    assertEquals("Plomberie et chauffage", modifiee.getNom());
    assertEquals("Nouveau libelle", modifiee.getDescription());
  }

  @Test
  void modifier_une_categorie_en_gardant_son_nom_est_permis() {
    CategorieMetier modifiee = catalogueService.modifierCategorie(1L, "Plomberie", "Precision");

    assertEquals("Plomberie", modifiee.getNom());
    assertEquals("Precision", modifiee.getDescription());
  }

  @Test
  void refuse_de_renommer_une_categorie_avec_le_nom_d_une_autre() {
    assertThrows(
        RegleMetierException.class,
        () -> catalogueService.modifierCategorie(2L, "Plomberie", null));
  }

  @Test
  void refuse_de_modifier_une_categorie_inexistante() {
    RessourceIntrouvableException erreur =
        assertThrows(
            RessourceIntrouvableException.class,
            () -> catalogueService.modifierCategorie(99L, "Inconnue", null));

    assertEquals("Categorie introuvable", erreur.getMessage());
  }

  @Test
  void cree_une_specialite_dans_une_categorie_existante() {
    Specialite creee = catalogueService.creerSpecialite(2L, "Depannage electrique", "Urgence");

    assertEquals(2L, creee.getCategorieId());
    assertEquals(4, specialiteRepository.toutes().size());
  }

  @Test
  void refuse_une_specialite_dans_une_categorie_inexistante() {
    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () -> catalogueService.creerSpecialite(99L, "Inconnue", null));

    assertEquals("Categorie introuvable", erreur.getMessage());
  }

  @Test
  void refuse_une_specialite_deja_presente_dans_la_categorie() {
    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () -> catalogueService.creerSpecialite(1L, "Fuite d'eau", null));

    assertEquals("Cette specialite existe deja dans cette categorie", erreur.getMessage());
  }

  @Test
  void le_meme_nom_de_specialite_reste_possible_dans_une_autre_categorie() {
    Specialite creee = catalogueService.creerSpecialite(2L, "Fuite d'eau", null);

    assertEquals("Fuite d'eau", creee.getNom());
  }

  @Test
  void modifie_une_specialite() {
    Specialite modifiee = catalogueService.modifierSpecialite(1L, "Fuite", "Fuite simple");

    assertEquals("Fuite", modifiee.getNom());
    assertEquals("Fuite simple", modifiee.getDescription());
  }

  @Test
  void refuse_de_renommer_une_specialite_comme_une_autre_de_sa_categorie() {
    assertThrows(
        RegleMetierException.class,
        () -> catalogueService.modifierSpecialite(1L, "Debouchage", null));
  }

  @Test
  void refuse_de_modifier_une_specialite_inexistante() {
    RessourceIntrouvableException erreur =
        assertThrows(
            RessourceIntrouvableException.class,
            () -> catalogueService.modifierSpecialite(99L, "Inconnue", null));

    assertEquals("Specialite introuvable", erreur.getMessage());
  }
}
