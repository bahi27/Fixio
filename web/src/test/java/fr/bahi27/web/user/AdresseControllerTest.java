package fr.bahi27.web.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.user.AdresseService;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.user.Adresse;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.web.common.FakeAdresseRepository;
import fr.bahi27.web.common.FakeUtilisateurRepository;
import fr.bahi27.web.common.UtilisateurCourant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class AdresseControllerTest {

  private FakeAdresseRepository adresseRepository;
  private AdresseController controller;
  private MockHttpServletRequest requete;
  private Utilisateur connecte;

  @BeforeEach
  void preparer() {
    adresseRepository = new FakeAdresseRepository();
    controller = new AdresseController(new AdresseService(adresseRepository));
    connecte =
        new FakeUtilisateurRepository()
            .sauvegarder(
                new Utilisateur("jean@exemple.fr", "hache", "Dupont", "Jean", null, Role.CLIENT));
    requete = new MockHttpServletRequest();
    requete.setAttribute(UtilisateurCourant.ATTRIBUT_UTILISATEUR, connecte);
  }

  @Test
  void ajoute_puis_liste_une_adresse_par_defaut() {
    AdresseReponse creee = controller.ajouter(requete, corps("1 rue A", false));

    assertTrue(creee.parDefaut());
    List<AdresseReponse> adresses = controller.lister(requete);
    assertEquals(1, adresses.size());
    assertEquals("1 rue A", adresses.get(0).rue());
  }

  @Test
  void change_l_adresse_par_defaut() {
    controller.ajouter(requete, corps("1 rue A", false));
    AdresseReponse seconde = controller.ajouter(requete, corps("2 rue B", false));

    AdresseReponse choisie = controller.definirParDefaut(requete, seconde.id());

    assertTrue(choisie.parDefaut());
    assertEquals(1, controller.lister(requete).stream().filter(AdresseReponse::parDefaut).count());
  }

  @Test
  void ne_voit_pas_les_adresses_d_un_autre_utilisateur() {
    adresseRepository.sauvegarder(new Adresse(2L, "9 rue Z", "75002", "Paris", "France", true));

    assertTrue(controller.lister(requete).isEmpty());
  }

  @Test
  void refuse_de_modifier_l_adresse_d_un_autre() {
    Adresse autre =
        adresseRepository.sauvegarder(new Adresse(2L, "9 rue Z", "75002", "Paris", "France", true));

    assertThrows(
        RessourceIntrouvableException.class,
        () -> controller.definirParDefaut(requete, autre.getId()));
    assertThrows(
        RessourceIntrouvableException.class, () -> controller.supprimer(requete, autre.getId()));
  }

  @Test
  void supprime_une_adresse() {
    AdresseReponse premiere = controller.ajouter(requete, corps("1 rue A", false));
    AdresseReponse seconde = controller.ajouter(requete, corps("2 rue B", false));

    controller.supprimer(requete, seconde.id());

    assertEquals(1, controller.lister(requete).size());
    assertEquals(premiere.id(), controller.lister(requete).get(0).id());
  }

  private AdresseRequete corps(String rue, boolean parDefaut) {
    return new AdresseRequete(rue, "75001", "Paris", "France", parDefaut);
  }
}
