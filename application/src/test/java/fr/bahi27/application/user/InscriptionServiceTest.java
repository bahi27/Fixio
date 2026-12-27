package fr.bahi27.application.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.application.notification.FauxCourriel;
import fr.bahi27.application.notification.NotificationsDeTest;
import fr.bahi27.application.request.TransactionDirecte;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InscriptionServiceTest {

  private FakeUtilisateurRepository utilisateurRepository;
  private InscriptionService inscriptionService;
  private final FauxCourriel courriel = new FauxCourriel();

  @BeforeEach
  void preparer() {
    utilisateurRepository = new FakeUtilisateurRepository();
    FakeJetonRepository jetons = new FakeJetonRepository();
    ConfirmationEmailService confirmation =
        new ConfirmationEmailService(
            utilisateurRepository,
            new EmissionJetonCourriel(new FakeJetonCourrielRepository(), jetons),
            courriel,
            NotificationsDeTest.LIENS,
            new TransactionDirecte());
    inscriptionService =
        new InscriptionService(utilisateurRepository, new FakePasswordHasher(), confirmation);
  }

  @Test
  void inscrit_un_client_et_hache_le_mot_de_passe() {
    Utilisateur cree =
        inscriptionService.inscrire(
            new InscriptionCommand(
                "Jean.Dupont@Exemple.fr",
                "motdepasse-solide",
                "Dupont",
                "Jean",
                "0600000000",
                Role.CLIENT));

    assertEquals("jean.dupont@exemple.fr", cree.getEmail());
    assertEquals("jean.dupont@exemple.fr", courriel.dernier().destinataire());
    assertEquals(Role.CLIENT, cree.getRole());
    assertEquals("hache:motdepasse-solide", cree.getMotDePasseHash());
    assertNotEquals("motdepasse-solide", cree.getMotDePasseHash());
    assertEquals(
        cree.getId(), utilisateurRepository.trouverParId(cree.getId()).orElseThrow().getId());
  }

  @Test
  void accepte_le_role_artisan() {
    Utilisateur cree =
        inscriptionService.inscrire(
            new InscriptionCommand(
                "artisan@exemple.fr",
                "motdepasse-solide",
                "Martin",
                "Luc",
                "0611223344",
                Role.ARTISAN));

    assertEquals(Role.ARTISAN, cree.getRole());
  }

  @Test
  void un_artisan_ne_s_inscrit_pas_sans_telephone() {
    for (String telephone : new String[] {null, "  "}) {
      InscriptionCommand commande =
          new InscriptionCommand(
              "artisan@exemple.fr", "motdepasse-solide", "Martin", "Luc", telephone, Role.ARTISAN);

      assertThrows(RegleMetierException.class, () -> inscriptionService.inscrire(commande));
    }
  }

  @Test
  void un_client_s_inscrit_sans_telephone() {
    Utilisateur cree =
        inscriptionService.inscrire(
            new InscriptionCommand(
                "client@exemple.fr", "motdepasse-solide", "Martin", "Luc", null, Role.CLIENT));

    assertEquals(Role.CLIENT, cree.getRole());
  }

  @Test
  void refuse_le_role_admin() {
    InscriptionCommand commande =
        new InscriptionCommand(
            "admin@exemple.fr", "motdepasse-solide", "Admin", "Moi", null, Role.ADMIN);

    assertThrows(RegleMetierException.class, () -> inscriptionService.inscrire(commande));
  }

  @Test
  void refuse_un_email_deja_utilise_sans_tenir_compte_de_la_casse() {
    InscriptionCommand premiere =
        new InscriptionCommand(
            "jean@exemple.fr", "motdepasse-solide", "Dupont", "Jean", null, Role.CLIENT);
    inscriptionService.inscrire(premiere);

    InscriptionCommand seconde =
        new InscriptionCommand(
            "JEAN@exemple.fr", "motdepasse-solide", "Dupont", "Jean", null, Role.CLIENT);

    RegleMetierException erreur =
        assertThrows(RegleMetierException.class, () -> inscriptionService.inscrire(seconde));
    assertEquals("Cet email est deja utilise", erreur.getMessage());
  }

  @Test
  void refuse_un_mot_de_passe_trop_court() {
    InscriptionCommand commande =
        new InscriptionCommand("jean@exemple.fr", "court", "Dupont", "Jean", null, Role.CLIENT);

    assertThrows(RegleMetierException.class, () -> inscriptionService.inscrire(commande));
  }

  @Test
  void refuse_un_email_invalide() {
    InscriptionCommand commande =
        new InscriptionCommand(
            "sans-arobase", "motdepasse-solide", "Dupont", "Jean", null, Role.CLIENT);

    assertThrows(RegleMetierException.class, () -> inscriptionService.inscrire(commande));
  }
}
