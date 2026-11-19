package fr.bahi27.application.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthentificationServiceTest {

  private FakeUtilisateurRepository utilisateurRepository;
  private FakeJetonRepository jetonRepository;
  private AuthentificationService authentificationService;

  @BeforeEach
  void preparer() {
    utilisateurRepository = new FakeUtilisateurRepository();
    jetonRepository = new FakeJetonRepository();
    authentificationService =
        new AuthentificationService(utilisateurRepository, jetonRepository, jetonRepository);
  }

  @Test
  void retrouve_l_utilisateur_derriere_un_jeton_valide() {
    Utilisateur utilisateur = creerUtilisateur();
    enregistrerJeton(utilisateur.getId(), "jeton-valide", Instant.now().plusSeconds(3600), null);

    assertEquals(
        utilisateur.getId(),
        authentificationService.authentifier("jeton-valide").orElseThrow().getId());
  }

  @Test
  void refuse_un_jeton_inconnu() {
    creerUtilisateur();

    assertTrue(authentificationService.authentifier("jeton-inconnu").isEmpty());
  }

  @Test
  void refuse_un_jeton_absent() {
    assertTrue(authentificationService.authentifier(null).isEmpty());
    assertTrue(authentificationService.authentifier("  ").isEmpty());
  }

  @Test
  void refuse_un_jeton_expire() {
    Utilisateur utilisateur = creerUtilisateur();
    enregistrerJeton(utilisateur.getId(), "jeton-expire", Instant.now().minusSeconds(60), null);

    assertTrue(authentificationService.authentifier("jeton-expire").isEmpty());
  }

  @Test
  void refuse_un_jeton_revoque() {
    Utilisateur utilisateur = creerUtilisateur();
    enregistrerJeton(
        utilisateur.getId(), "jeton-revoque", Instant.now().plusSeconds(3600), Instant.now());

    assertTrue(authentificationService.authentifier("jeton-revoque").isEmpty());
  }

  @Test
  void refuse_un_utilisateur_desactive() {
    Utilisateur utilisateur = creerUtilisateur();
    utilisateur.desactiver();
    utilisateurRepository.sauvegarder(utilisateur);
    enregistrerJeton(utilisateur.getId(), "jeton-actif", Instant.now().plusSeconds(3600), null);

    assertTrue(authentificationService.authentifier("jeton-actif").isEmpty());
  }

  private Utilisateur creerUtilisateur() {
    return utilisateurRepository.sauvegarder(
        new Utilisateur(
            "jean@exemple.fr", "hache:motdepasse-solide", "Dupont", "Jean", null, Role.CLIENT));
  }

  private void enregistrerJeton(
      Long utilisateurId, String jeton, Instant expireLe, Instant revoqueLe) {
    jetonRepository.sauvegarder(
        new Jeton(
            null,
            utilisateurId,
            jetonRepository.empreinte(jeton),
            Instant.now(),
            expireLe,
            revoqueLe));
  }
}
