package fr.bahi27.application.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.notification.FauxCourriel;
import fr.bahi27.application.notification.NotificationsDeTest;
import fr.bahi27.application.request.TransactionDirecte;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.user.JetonCourriel;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConfirmationEmailServiceTest {

  private final FakeUtilisateurRepository utilisateurs = new FakeUtilisateurRepository();
  private final FakeJetonCourrielRepository jetons = new FakeJetonCourrielRepository();
  private final FauxCourriel courriel = new FauxCourriel();
  private final TransactionDirecte transaction = new TransactionDirecte();
  private ConfirmationEmailService service;
  private Utilisateur marie;

  @BeforeEach
  void preparer() {
    service =
        new ConfirmationEmailService(
            utilisateurs,
            new EmissionJetonCourriel(jetons, new FakeJetonRepository()),
            courriel,
            NotificationsDeTest.LIENS,
            transaction);
    marie =
        utilisateurs.sauvegarder(
            new Utilisateur("marie@exemple.fr", "hash", "Dupont", "Marie", null, Role.CLIENT));
  }

  @Test
  void envoyer_poste_un_lien_dont_le_jeton_n_est_stocke_qu_en_empreinte() {
    service.envoyer(marie.getId());

    assertEquals("marie@exemple.fr", courriel.dernier().destinataire());
    assertTrue(courriel.dernier().corps().contains("https://fixio.test/confirmation-email#jeton="));
    String jeton = courriel.dernierJeton();
    assertTrue(jetons.tous().stream().noneMatch(j -> j.getEmpreinte().equals(jeton)));
    assertEquals(1, transaction.nombreAppels());
  }

  @Test
  void confirmer_marque_l_adresse_et_le_lien_ne_sert_qu_une_fois() {
    service.envoyer(marie.getId());
    String jeton = courriel.dernierJeton();

    service.confirmer(jeton);

    assertTrue(utilisateurs.trouverParId(marie.getId()).orElseThrow().estEmailConfirme());
    RegleMetierException refus =
        assertThrows(RegleMetierException.class, () -> service.confirmer(jeton));
    assertEquals(JetonCourriel.LIEN_INVALIDE, refus.getMessage());
  }

  @Test
  void un_nouvel_envoi_invalide_le_lien_precedent() {
    service.envoyer(marie.getId());
    String ancien = courriel.dernierJeton();
    service.envoyer(marie.getId());

    assertNotEquals(ancien, courriel.dernierJeton());
    assertThrows(RegleMetierException.class, () -> service.confirmer(ancien));
    service.confirmer(courriel.dernierJeton());
  }

  @Test
  void rien_n_est_envoye_a_une_adresse_deja_confirmee() {
    marie.confirmerEmail(Instant.now());
    utilisateurs.sauvegarder(marie);

    service.envoyer(marie.getId());

    assertTrue(courriel.envoyes().isEmpty());
  }

  @Test
  void jeton_inconnu_vide_ou_compte_inconnu_sont_refuses() {
    assertThrows(RegleMetierException.class, () -> service.confirmer("inconnu"));
    assertThrows(RegleMetierException.class, () -> service.confirmer(" "));
    assertThrows(RegleMetierException.class, () -> service.confirmer(null));
    assertThrows(RessourceIntrouvableException.class, () -> service.envoyer(999L));
    assertFalse(utilisateurs.trouverParId(marie.getId()).orElseThrow().estEmailConfirme());
  }
}
