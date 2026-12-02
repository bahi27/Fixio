package fr.bahi27.application.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.user.Adresse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AdresseServiceTest {

  private static final Long UTILISATEUR = 1L;
  private static final Long AUTRE_UTILISATEUR = 2L;

  private FakeAdresseRepository adresseRepository;
  private AdresseService adresseService;

  @BeforeEach
  void preparer() {
    adresseRepository = new FakeAdresseRepository();
    adresseService = new AdresseService(adresseRepository);
  }

  @Test
  void la_premiere_adresse_devient_par_defaut() {
    Adresse adresse = adresseService.ajouter(UTILISATEUR, commande("1 rue A", false));

    assertTrue(adresse.estParDefaut());
  }

  @Test
  void une_nouvelle_adresse_par_defaut_retire_le_defaut_de_l_ancienne() {
    adresseService.ajouter(UTILISATEUR, commande("1 rue A", false));

    adresseService.ajouter(UTILISATEUR, commande("2 rue B", true));

    List<Adresse> adresses = adresseService.lister(UTILISATEUR);
    assertEquals(2, adresses.size());
    assertEquals(1, adresses.stream().filter(Adresse::estParDefaut).count());
    assertTrue(adresses.get(1).estParDefaut());
  }

  @Test
  void definir_par_defaut_retire_le_defaut_des_autres() {
    adresseService.ajouter(UTILISATEUR, commande("1 rue A", false));
    Adresse seconde = adresseService.ajouter(UTILISATEUR, commande("2 rue B", false));

    Adresse choisie = adresseService.definirParDefaut(UTILISATEUR, seconde.getId());

    assertTrue(choisie.estParDefaut());
    List<Adresse> adresses = adresseService.lister(UTILISATEUR);
    assertEquals(1, adresses.stream().filter(Adresse::estParDefaut).count());
    assertFalse(adresses.get(0).estParDefaut());
  }

  @Test
  void refuse_une_adresse_qui_appartient_a_un_autre_utilisateur() {
    Adresse sienne = adresseService.ajouter(AUTRE_UTILISATEUR, commande("1 rue A", false));

    RessourceIntrouvableException erreur =
        assertThrows(
            RessourceIntrouvableException.class,
            () -> adresseService.definirParDefaut(UTILISATEUR, sienne.getId()));

    assertEquals("Adresse introuvable", erreur.getMessage());
    assertEquals(0, adresseService.lister(UTILISATEUR).size());
  }

  @Test
  void refuse_de_supprimer_l_adresse_par_defaut_s_il_en_reste_d_autres() {
    Adresse premiere = adresseService.ajouter(UTILISATEUR, commande("1 rue A", false));
    adresseService.ajouter(UTILISATEUR, commande("2 rue B", false));

    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () -> adresseService.supprimer(UTILISATEUR, premiere.getId()));

    assertTrue(erreur.getMessage().contains("autre adresse par defaut"));
    assertEquals(2, adresseService.lister(UTILISATEUR).size());
  }

  @Test
  void supprime_une_adresse_non_par_defaut() {
    adresseService.ajouter(UTILISATEUR, commande("1 rue A", false));
    Adresse seconde = adresseService.ajouter(UTILISATEUR, commande("2 rue B", false));

    adresseService.supprimer(UTILISATEUR, seconde.getId());

    assertEquals(1, adresseService.lister(UTILISATEUR).size());
  }

  @Test
  void supprime_la_derniere_adresse() {
    Adresse seule = adresseService.ajouter(UTILISATEUR, commande("1 rue A", false));

    adresseService.supprimer(UTILISATEUR, seule.getId());

    assertTrue(adresseService.lister(UTILISATEUR).isEmpty());
  }

  @Test
  void le_lieu_d_intervention_ne_contient_que_la_ville_et_le_code_postal() {
    Adresse adresse = adresseService.ajouter(UTILISATEUR, commande("1 rue A", false));

    LieuIntervention lieu = adresseService.trouverLieuIntervention(UTILISATEUR, adresse.getId());

    assertEquals(new LieuIntervention(adresse.getId(), "75001", "Paris"), lieu);
  }

  @Test
  void le_lieu_d_une_adresse_d_autrui_ou_absente_est_introuvable_sans_distinction() {
    Adresse adresseAutrui = adresseService.ajouter(AUTRE_UTILISATEUR, commande("2 rue B", true));

    RessourceIntrouvableException autrui =
        assertThrows(
            RessourceIntrouvableException.class,
            () -> adresseService.trouverLieuIntervention(UTILISATEUR, adresseAutrui.getId()));
    RessourceIntrouvableException absente =
        assertThrows(
            RessourceIntrouvableException.class,
            () -> adresseService.trouverLieuIntervention(UTILISATEUR, 999L));

    assertEquals(absente.getMessage(), autrui.getMessage());
  }

  private AdresseCommand commande(String rue, boolean parDefaut) {
    return new AdresseCommand(rue, "75001", "Paris", "France", parDefaut);
  }
}
