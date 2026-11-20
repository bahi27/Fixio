package fr.bahi27.application.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AdminInitialServiceTest {

  private FakeUtilisateurRepository utilisateurRepository;
  private AdminInitialService adminInitialService;

  @BeforeEach
  void preparer() {
    utilisateurRepository = new FakeUtilisateurRepository();
    adminInitialService = new AdminInitialService(utilisateurRepository, new FakePasswordHasher());
  }

  @Test
  void cree_un_administrateur_avec_le_mot_de_passe_hache() {
    Utilisateur admin =
        adminInitialService.creerSiAbsent("Admin@Exemple.fr", "motdepasse-solide").orElseThrow();

    assertEquals("admin@exemple.fr", admin.getEmail());
    assertEquals(Role.ADMIN, admin.getRole());
    assertEquals("hache:motdepasse-solide", admin.getMotDePasseHash());
  }

  @Test
  void ne_cree_rien_sans_email() {
    assertTrue(adminInitialService.creerSiAbsent(null, "motdepasse-solide").isEmpty());
    assertTrue(adminInitialService.creerSiAbsent("  ", "motdepasse-solide").isEmpty());
  }

  @Test
  void ne_cree_rien_sans_mot_de_passe() {
    assertTrue(adminInitialService.creerSiAbsent("admin@exemple.fr", null).isEmpty());
    assertTrue(adminInitialService.creerSiAbsent("admin@exemple.fr", "").isEmpty());
  }

  @Test
  void ne_cree_pas_de_doublon_si_l_email_existe_deja() {
    utilisateurRepository.ajouter(
        new Utilisateur("admin@exemple.fr", "hache:autre", "Martin", "Luc", null, Role.ARTISAN));

    assertTrue(
        adminInitialService.creerSiAbsent("admin@exemple.fr", "motdepasse-solide").isEmpty());
    assertEquals(
        Role.ARTISAN,
        utilisateurRepository.trouverParEmail("admin@exemple.fr").orElseThrow().getRole());
  }

  @Test
  void refuse_un_mot_de_passe_hors_politique() {
    assertThrows(
        RegleMetierException.class,
        () -> adminInitialService.creerSiAbsent("admin@exemple.fr", "court"));
    assertTrue(utilisateurRepository.trouverParEmail("admin@exemple.fr").isEmpty());
  }
}
