package fr.bahi27.application.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MotDePasseServiceTest {

  private FakeUtilisateurRepository utilisateurRepository;
  private FakeJetonRepository jetonRepository;
  private MotDePasseService motDePasseService;
  private Utilisateur connecte;

  @BeforeEach
  void preparer() {
    utilisateurRepository = new FakeUtilisateurRepository();
    jetonRepository = new FakeJetonRepository();
    motDePasseService =
        new MotDePasseService(utilisateurRepository, jetonRepository, new FakePasswordHasher());
    connecte =
        utilisateurRepository.sauvegarder(
            new Utilisateur(
                "jean@exemple.fr", "hache:motdepasse-solide", "Dupont", "Jean", null, Role.CLIENT));
  }

  @Test
  void change_le_mot_de_passe_quand_l_ancien_est_bon() {
    motDePasseService.changer(connecte.getId(), "motdepasse-solide", "nouveau-mot-de-passe");

    Utilisateur apres = utilisateurRepository.trouverParId(connecte.getId()).orElseThrow();
    assertEquals("hache:nouveau-mot-de-passe", apres.getMotDePasseHash());
  }

  @Test
  void refuse_un_ancien_mot_de_passe_faux() {
    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () ->
                motDePasseService.changer(
                    connecte.getId(), "mauvais-mot-de-passe", "autre-mot-de-passe"));

    assertEquals(MotDePasseService.MESSAGE_ANCIEN_INCORRECT, erreur.getMessage());
    assertTrue(
        utilisateurRepository
            .trouverParId(connecte.getId())
            .orElseThrow()
            .getMotDePasseHash()
            .contains("motdepasse-solide"));
  }

  @Test
  void refuse_un_nouveau_mot_de_passe_hors_politique() {
    assertThrows(
        RegleMetierException.class,
        () -> motDePasseService.changer(connecte.getId(), "motdepasse-solide", "court"));
  }

  @Test
  void revoque_tous_les_jetons_de_l_utilisateur() {
    jetonRepository.sauvegarder(
        new Jeton(
            connecte.getId(), "empreinte:un", Instant.now(), Instant.now().plusSeconds(3600)));
    jetonRepository.sauvegarder(
        new Jeton(
            connecte.getId(), "empreinte:deux", Instant.now(), Instant.now().plusSeconds(3600)));

    motDePasseService.changer(connecte.getId(), "motdepasse-solide", "nouveau-mot-de-passe");

    assertTrue(jetonRepository.trouverParEmpreinte("empreinte:un").isEmpty());
    assertTrue(jetonRepository.trouverParEmpreinte("empreinte:deux").isEmpty());
  }
}
