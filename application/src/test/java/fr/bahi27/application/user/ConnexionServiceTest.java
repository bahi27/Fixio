package fr.bahi27.application.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConnexionServiceTest {

  private static final String MOT_DE_PASSE = "motdepasse-solide";

  private FakeUtilisateurRepository utilisateurRepository;
  private FakeJetonRepository jetonRepository;
  private ConnexionService connexionService;

  @BeforeEach
  void preparer() {
    utilisateurRepository = new FakeUtilisateurRepository();
    jetonRepository = new FakeJetonRepository();
    connexionService =
        new ConnexionService(
            utilisateurRepository, jetonRepository, new FakePasswordHasher(), jetonRepository);
  }

  @Test
  void connecte_et_delivre_un_jeton() {
    Utilisateur utilisateur = creerUtilisateur("jean@exemple.fr");

    ConnexionResultat resultat = connexionService.connecter("jean@exemple.fr", MOT_DE_PASSE);

    assertNotNull(resultat.jeton());
    assertNotEquals(MOT_DE_PASSE, resultat.jeton());
    assertEquals(utilisateur.getId(), resultat.utilisateur().getId());
    Jeton jeton =
        jetonRepository.trouverParEmpreinte("empreinte:" + resultat.jeton()).orElseThrow();
    assertEquals(utilisateur.getId(), jeton.getUtilisateurId());
    assertTrue(jeton.getExpireLe().isAfter(Instant.now()));
  }

  @Test
  void refuse_un_email_inconnu_avec_le_message_generique() {
    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () -> connexionService.connecter("inconnu@exemple.fr", MOT_DE_PASSE));

    assertEquals(ConnexionService.MESSAGE_ECHEC, erreur.getMessage());
  }

  @Test
  void refuse_un_mot_de_passe_faux_avec_le_meme_message() {
    creerUtilisateur("jean@exemple.fr");

    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () -> connexionService.connecter("jean@exemple.fr", "mauvais-mot-de-passe"));

    assertEquals(ConnexionService.MESSAGE_ECHEC, erreur.getMessage());
  }

  @Test
  void verrouille_le_compte_apres_cinq_echecs() {
    Utilisateur utilisateur = creerUtilisateur("jean@exemple.fr");
    for (int essai = 0; essai < Utilisateur.MAX_ECHECS_CONNEXION; essai++) {
      assertThrows(
          RegleMetierException.class,
          () -> connexionService.connecter("jean@exemple.fr", "mauvais-mot-de-passe"));
    }

    assertTrue(utilisateurRepository.retrouver(utilisateur.getId()).estVerrouille(Instant.now()));
    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () -> connexionService.connecter("jean@exemple.fr", MOT_DE_PASSE));
    assertEquals("Ce compte est temporairement verrouille", erreur.getMessage());
  }

  @Test
  void refuse_un_compte_desactive() {
    Utilisateur utilisateur = creerUtilisateur("jean@exemple.fr");
    utilisateur.desactiver();
    utilisateurRepository.sauvegarder(utilisateur);

    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () -> connexionService.connecter("jean@exemple.fr", MOT_DE_PASSE));
    assertEquals("Ce compte n'est pas actif", erreur.getMessage());
  }

  @Test
  void reinitialise_les_echecs_apres_une_connexion_reussie() {
    Utilisateur utilisateur = creerUtilisateur("jean@exemple.fr");
    assertThrows(
        RegleMetierException.class,
        () -> connexionService.connecter("jean@exemple.fr", "mauvais-mot-de-passe"));

    connexionService.connecter("jean@exemple.fr", MOT_DE_PASSE);

    assertEquals(0, utilisateurRepository.retrouver(utilisateur.getId()).getNbEchecsConnexion());
  }

  @Test
  void fait_le_meme_nombre_de_calculs_de_hachage_pour_un_email_inconnu() {
    creerUtilisateur("jean@exemple.fr");
    CompteurPasswordHasher compteur = new CompteurPasswordHasher();
    ConnexionService service =
        new ConnexionService(utilisateurRepository, jetonRepository, compteur, jetonRepository);

    assertThrows(
        RegleMetierException.class,
        () -> service.connecter("jean@exemple.fr", "mauvais-mot-de-passe"));
    int calculsEmailConnu = compteur.appelsCorrespond();

    compteur.reinitialiser();
    assertThrows(
        RegleMetierException.class,
        () -> service.connecter("inconnu@exemple.fr", "mauvais-mot-de-passe"));
    int calculsEmailInconnu = compteur.appelsCorrespond();

    assertEquals(1, calculsEmailConnu);
    assertEquals(calculsEmailConnu, calculsEmailInconnu);
  }

  @Test
  void traite_un_email_invalide_comme_un_email_inconnu() {
    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () -> connexionService.connecter("pas-un-email", MOT_DE_PASSE));

    assertEquals(ConnexionService.MESSAGE_ECHEC, erreur.getMessage());
  }

  @Test
  void accepte_un_email_sans_tenir_compte_des_majuscules() {
    creerUtilisateur("jean@exemple.fr");

    ConnexionResultat resultat = connexionService.connecter("  Jean@Exemple.FR ", MOT_DE_PASSE);

    assertEquals("jean@exemple.fr", resultat.utilisateur().getEmail());
  }

  private Utilisateur creerUtilisateur(String email) {
    Utilisateur utilisateur =
        new Utilisateur(email, "hache:" + MOT_DE_PASSE, "Dupont", "Jean", null, Role.CLIENT);
    return utilisateurRepository.sauvegarder(utilisateur);
  }
}
