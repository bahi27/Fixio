package fr.bahi27.web.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.application.user.AdministrationUtilisateurService;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.web.common.FakeAudit;
import fr.bahi27.web.common.FakeJetonRepository;
import fr.bahi27.web.common.FakeUtilisateurRepository;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.RequetesDeTest;
import fr.bahi27.web.request.TransactionDirecte;
import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import tools.jackson.databind.json.JsonMapper;

class AdminUtilisateurControllerTest {

  private FakeUtilisateurRepository utilisateurs;
  private FakeJetonRepository jetons;
  private FakeAudit audit;
  private AdminUtilisateurController controller;
  private MockHttpServletRequest requeteAdmin;
  private Long clientId;

  @BeforeEach
  void preparer() {
    utilisateurs = new FakeUtilisateurRepository();
    jetons = new FakeJetonRepository();
    audit = new FakeAudit();
    controller =
        new AdminUtilisateurController(
            new AdministrationUtilisateurService(
                utilisateurs, jetons, audit, new TransactionDirecte()));
    requeteAdmin = RequetesDeTest.de(1L, Role.ADMIN);
    clientId =
        utilisateurs
            .sauvegarder(
                new Utilisateur(
                    "jean.dupont@exemple.fr",
                    "hache-secrete",
                    "Dupont",
                    "Jean",
                    "0612345678",
                    Role.CLIENT))
            .getId();
  }

  @Test
  void la_liste_n_expose_que_l_email_masque() {
    PageReponse<UtilisateurAdminReponse> page =
        controller.lister(Role.CLIENT, StatutUtilisateur.ACTIF, null, 0, 20);

    UtilisateurAdminReponse ligne = page.elements().getFirst();
    assertEquals("j***@exemple.fr", ligne.emailMasque());
    assertEquals(Role.CLIENT, ligne.role());
  }

  @Test
  void la_reponse_a_exactement_les_champs_attendus() {
    List<String> champs =
        Arrays.stream(UtilisateurAdminReponse.class.getRecordComponents())
            .map(RecordComponent::getName)
            .toList();

    assertEquals(List.of("id", "emailMasque", "role", "statut", "creeLe"), champs);
  }

  @Test
  void le_json_brut_ne_contient_aucune_coordonnee() {
    String json =
        JsonMapper.builder().build().writeValueAsString(controller.lister(null, null, null, 0, 20));

    for (String interdit : List.of("jean.dupont", "Dupont", "Jean", "0612345678", "hache")) {
      assertFalse(json.contains(interdit), interdit);
    }
  }

  @Test
  void suspendre_revoque_les_sessions_et_journalise_l_adresse_ip() {
    Instant maintenant = Instant.now();
    jetons.sauvegarder(new Jeton(clientId, "empreinte", maintenant, maintenant.plusSeconds(60)));

    UtilisateurAdminReponse reponse =
        controller.suspendre(requeteAdmin, clientId, new SuspensionRequete("Abus"));

    assertEquals(StatutUtilisateur.SUSPENDU, reponse.statut());
    assertEquals(0, jetons.taille());
    assertEquals(ActionAudit.UTILISATEUR_SUSPENDU, audit.evenements().getFirst().action());
    assertEquals("192.0.2.1", audit.evenements().getFirst().adresseIp());
    assertEquals(EvenementAudit.MOTIF_FOURNI, audit.evenements().getFirst().detail());
  }

  @Test
  void suspendre_sans_corps_puis_reactiver() {
    controller.suspendre(requeteAdmin, clientId, null);
    assertNull(audit.evenements().getFirst().detail());

    UtilisateurAdminReponse reponse = controller.reactiver(requeteAdmin, clientId);

    assertEquals(StatutUtilisateur.ACTIF, reponse.statut());
  }

  @Test
  void erreurs_compte_inconnu_page_trop_grande_et_reactivation_d_un_actif() {
    assertThrows(
        RessourceIntrouvableException.class, () -> controller.suspendre(requeteAdmin, 999L, null));
    assertThrows(RegleMetierException.class, () -> controller.lister(null, null, null, 0, 51));
    assertThrows(RegleMetierException.class, () -> controller.reactiver(requeteAdmin, clientId));
  }
}
