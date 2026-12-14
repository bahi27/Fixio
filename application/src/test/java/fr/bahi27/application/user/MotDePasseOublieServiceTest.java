package fr.bahi27.application.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.notification.FauxCourriel;
import fr.bahi27.application.notification.NotificationsDeTest;
import fr.bahi27.application.request.TransactionDirecte;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.UsageJeton;
import fr.bahi27.domain.user.Utilisateur;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MotDePasseOublieServiceTest {

  private static final String NOUVEAU = "un-nouveau-mot-de-passe";

  private final FakeUtilisateurRepository utilisateurs = new FakeUtilisateurRepository();
  private final FakeJetonRepository sessions = new FakeJetonRepository();
  private final FakeJetonCourrielRepository jetons = new FakeJetonCourrielRepository();
  private final FauxCourriel courriel = new FauxCourriel();
  private MotDePasseOublieService service;
  private Utilisateur marie;

  @BeforeEach
  void preparer() {
    service =
        new MotDePasseOublieService(
            utilisateurs,
            sessions,
            new FakePasswordHasher(),
            new EmissionJetonCourriel(jetons, sessions),
            courriel,
            NotificationsDeTest.LIENS,
            new TransactionDirecte());
    marie =
        utilisateurs.sauvegarder(
            new Utilisateur("marie@exemple.fr", "hash", "Dupont", "Marie", null, Role.CLIENT));
  }

  @Test
  void une_adresse_connue_recoit_un_lien_et_une_inconnue_rien_sans_erreur() {
    service.demander("inconnu@exemple.fr");
    assertTrue(courriel.envoyes().isEmpty());

    service.demander(" Marie@Exemple.fr ");

    assertEquals("marie@exemple.fr", courriel.dernier().destinataire());
    assertTrue(courriel.dernier().corps().contains("https://fixio.test/reinitialisation#jeton="));
  }

  @Test
  void reinitialiser_change_le_mot_de_passe_deconnecte_et_confirme_l_adresse() {
    marie.enregistrerEchecConnexion(Instant.now());
    utilisateurs.sauvegarder(marie);
    sessions.sauvegarder(
        new Jeton(marie.getId(), "s", Instant.now(), Instant.now().plusSeconds(60)));
    service.demander("marie@exemple.fr");

    service.reinitialiser(courriel.dernierJeton(), NOUVEAU);

    Utilisateur relue = utilisateurs.trouverParId(marie.getId()).orElseThrow();
    assertEquals("hache:" + NOUVEAU, relue.getMotDePasseHash());
    assertTrue(relue.estEmailConfirme());
    assertEquals(0, relue.getNbEchecsConnexion());
    assertTrue(sessions.trouverParEmpreinte("s").isEmpty());
  }

  @Test
  void le_lien_ne_sert_qu_une_fois_et_un_mot_de_passe_faible_ne_le_consomme_pas() {
    service.demander("marie@exemple.fr");
    String jeton = courriel.dernierJeton();

    assertThrows(RegleMetierException.class, () -> service.reinitialiser(jeton, "court"));
    service.reinitialiser(jeton, NOUVEAU);

    assertThrows(RegleMetierException.class, () -> service.reinitialiser(jeton, NOUVEAU));
  }

  @Test
  void un_compte_suspendu_ne_recoit_rien_et_son_ancien_lien_ne_sert_plus() {
    service.demander("marie@exemple.fr");
    String jeton = courriel.dernierJeton();
    marie.suspendre(Instant.now());
    utilisateurs.sauvegarder(marie);

    service.demander("marie@exemple.fr");

    assertEquals(1, courriel.envoyes().size());
    assertThrows(RegleMetierException.class, () -> service.reinitialiser(jeton, NOUVEAU));
    assertEquals(
        "hash", utilisateurs.trouverParId(marie.getId()).orElseThrow().getMotDePasseHash());
  }

  @Test
  void une_adresse_mal_formee_est_refusee_et_un_jeton_d_un_autre_usage_aussi() {
    assertThrows(RegleMetierException.class, () -> service.demander("pas-une-adresse"));
    String autreUsage =
        new EmissionJetonCourriel(jetons, sessions)
            .emettre(marie.getId(), UsageJeton.CONFIRMATION_EMAIL, Instant.now());

    assertThrows(RegleMetierException.class, () -> service.reinitialiser(autreUsage, NOUVEAU));
    assertNull(utilisateurs.trouverParId(marie.getId()).orElseThrow().getEmailConfirmeLe());
  }
}
