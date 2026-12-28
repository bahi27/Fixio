package fr.bahi27.application.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.notification.FauxCourriel;
import fr.bahi27.application.notification.NotificationsDeTest;
import fr.bahi27.application.request.TransactionDirecte;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ChangementEmailServiceTest {

  private final FakeUtilisateurRepository utilisateurs = new FakeUtilisateurRepository();
  private final FakeJetonCourrielRepository jetons = new FakeJetonCourrielRepository();
  private final FauxCourriel courriel = new FauxCourriel();
  private final TransactionDirecte transaction = new TransactionDirecte();
  private final FakePasswordHasher hasher = new FakePasswordHasher();
  private ChangementEmailService changement;
  private ConfirmationEmailService confirmation;
  private Utilisateur marie;

  @BeforeEach
  void preparer() {
    EmissionJetonCourriel emission = new EmissionJetonCourriel(jetons, new FakeJetonRepository());
    changement =
        new ChangementEmailService(
            utilisateurs, hasher, emission, courriel, NotificationsDeTest.LIENS, transaction);
    confirmation =
        new ConfirmationEmailService(
            utilisateurs, emission, courriel, NotificationsDeTest.LIENS, transaction);
    marie =
        utilisateurs.sauvegarder(
            new Utilisateur(
                "marie@exemple.fr", hasher.hacher("secret"), "Dupont", "Marie", null, Role.CLIENT));
  }

  @Test
  void le_lien_part_a_la_nouvelle_adresse_et_l_ancienne_reste_jusqu_au_clic() {
    changement.demander(marie.getId(), " Marie.Neuve@Exemple.FR ", "secret");

    assertEquals("marie.neuve@exemple.fr", courriel.dernier().destinataire());
    assertEquals("marie@exemple.fr", email());
  }

  @Test
  void le_clic_sur_le_lien_change_l_adresse_et_la_confirme() {
    changement.demander(marie.getId(), "marie.neuve@exemple.fr", "secret");

    confirmation.confirmer(courriel.dernierJeton());

    Utilisateur relue = utilisateurs.trouverParId(marie.getId()).orElseThrow();
    assertEquals("marie.neuve@exemple.fr", relue.getEmail());
    assertTrue(relue.estEmailConfirme());
  }

  @Test
  void un_mauvais_mot_de_passe_n_envoie_rien() {
    RegleMetierException refus =
        assertThrows(
            RegleMetierException.class,
            () -> changement.demander(marie.getId(), "marie.neuve@exemple.fr", "faux"));

    assertEquals(ChangementEmailService.MOT_DE_PASSE_INCORRECT, refus.getMessage());
    assertTrue(courriel.envoyes().isEmpty());
  }

  @Test
  void l_adresse_d_un_autre_compte_est_refusee() {
    utilisateurs.sauvegarder(
        new Utilisateur("pris@exemple.fr", "h", "Martin", "Alice", null, Role.CLIENT));

    RegleMetierException refus =
        assertThrows(
            RegleMetierException.class,
            () -> changement.demander(marie.getId(), "pris@exemple.fr", "secret"));

    assertEquals(ChangementEmailService.ADRESSE_PRISE, refus.getMessage());
  }

  @Test
  void l_adresse_prise_entre_la_demande_et_le_clic_fait_echouer_le_lien() {
    changement.demander(marie.getId(), "convoitee@exemple.fr", "secret");
    utilisateurs.sauvegarder(
        new Utilisateur("convoitee@exemple.fr", "h", "Martin", "Alice", null, Role.CLIENT));

    assertThrows(RegleMetierException.class, () -> confirmation.confirmer(courriel.dernierJeton()));
    assertEquals("marie@exemple.fr", email());
  }

  @Test
  void la_meme_adresse_est_refusee() {
    assertThrows(
        RegleMetierException.class,
        () -> changement.demander(marie.getId(), "MARIE@exemple.fr", "secret"));
  }

  private String email() {
    return utilisateurs.trouverParId(marie.getId()).orElseThrow().getEmail();
  }
}
