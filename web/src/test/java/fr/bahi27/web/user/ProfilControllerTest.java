package fr.bahi27.web.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.user.MotDePasseService;
import fr.bahi27.application.user.ProfilService;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.web.common.CookieSession;
import fr.bahi27.web.common.FakeJetonRepository;
import fr.bahi27.web.common.FakePasswordHasher;
import fr.bahi27.web.common.FakeUtilisateurRepository;
import fr.bahi27.web.common.UtilisateurCourant;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class ProfilControllerTest {

  private FakeUtilisateurRepository utilisateurRepository;
  private FakeJetonRepository jetonRepository;
  private FakePasswordHasher passwordHasher;
  private ProfilController controller;
  private MockHttpServletRequest requete;
  private Utilisateur connecte;

  @BeforeEach
  void preparer() {
    utilisateurRepository = new FakeUtilisateurRepository();
    jetonRepository = new FakeJetonRepository();
    passwordHasher = new FakePasswordHasher();
    controller =
        new ProfilController(
            new ProfilService(utilisateurRepository, jetonRepository),
            new MotDePasseService(utilisateurRepository, jetonRepository, passwordHasher),
            new CookieSession(true));
    connecte =
        utilisateurRepository.sauvegarder(
            new Utilisateur(
                "jean@exemple.fr", "hache:motdepasse-solide", "Dupont", "Jean", null, Role.CLIENT));
    requete = new MockHttpServletRequest();
    requete.setAttribute(UtilisateurCourant.ATTRIBUT_UTILISATEUR, connecte);
  }

  @Test
  void consulte_toujours_le_profil_de_l_utilisateur_connecte() {
    UtilisateurReponse reponse = controller.consulter(requete);

    assertEquals(connecte.getId(), reponse.id());
    assertEquals("jean@exemple.fr", reponse.email());
  }

  @Test
  void modifie_toujours_le_profil_de_l_utilisateur_connecte() {
    UtilisateurReponse reponse =
        controller.modifier(
            requete, new ModificationProfilRequete("jean@exemple.fr", "Martin", "Alice", null));

    assertEquals(connecte.getId(), reponse.id());
    assertEquals("Martin", reponse.nom());
    assertEquals(
        "Martin", utilisateurRepository.trouverParId(connecte.getId()).orElseThrow().getNom());
  }

  @Test
  void refuse_de_prendre_l_email_d_un_autre_utilisateur() {
    utilisateurRepository.sauvegarder(
        new Utilisateur("autre@exemple.fr", "hache", "Martin", "Alice", null, Role.CLIENT));

    org.junit.jupiter.api.Assertions.assertThrows(
        RegleMetierException.class,
        () ->
            controller.modifier(
                requete,
                new ModificationProfilRequete("autre@exemple.fr", "Dupont", "Jean", null)));
  }

  @Test
  void desactive_le_compte_connecte_et_revoque_ses_jetons() {
    jetonRepository.sauvegarder(
        new Jeton(
            null,
            connecte.getId(),
            "empreinte:jeton",
            Instant.now(),
            Instant.now().plusSeconds(3600),
            null));

    MockHttpServletResponse reponse = new MockHttpServletResponse();
    controller.desactiver(requete, reponse);

    Utilisateur desactive = utilisateurRepository.trouverParId(connecte.getId()).orElseThrow();
    assertEquals(StatutUtilisateur.DESACTIVE, desactive.getStatut());
    assertEquals(0, jetonRepository.taille());
    assertTrue(reponse.getHeader("Set-Cookie").contains("Max-Age=0"));
  }

  @Test
  void change_le_mot_de_passe_du_compte_connecte_et_revoque_ses_jetons() {
    jetonRepository.sauvegarder(
        new Jeton(
            null,
            connecte.getId(),
            "empreinte:jeton",
            Instant.now(),
            Instant.now().plusSeconds(3600),
            null));

    MockHttpServletResponse reponse = new MockHttpServletResponse();
    controller.changerMotDePasse(
        requete,
        reponse,
        new ChangementMotDePasseRequete("motdepasse-solide", "nouveau-mot-de-passe"));

    Utilisateur modifie = utilisateurRepository.trouverParId(connecte.getId()).orElseThrow();
    assertEquals("hache:nouveau-mot-de-passe", modifie.getMotDePasseHash());
    assertEquals(0, jetonRepository.taille());
    assertTrue(reponse.getHeader("Set-Cookie").contains("Max-Age=0"));
  }
}
