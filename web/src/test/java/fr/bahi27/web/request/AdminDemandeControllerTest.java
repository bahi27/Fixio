package fr.bahi27.web.request;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.application.request.ModerationDemandeService;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.LieuDemande;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.StatutDemande;
import fr.bahi27.domain.request.StatutOffre;
import fr.bahi27.domain.user.Role;
import fr.bahi27.web.common.FakeAudit;
import fr.bahi27.web.common.RequetesDeTest;
import java.lang.reflect.RecordComponent;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import tools.jackson.databind.json.JsonMapper;

class AdminDemandeControllerTest {

  private FakeDemandeRepository demandes;
  private FakeAudit audit;
  private AdminDemandeController controller;
  private MockHttpServletRequest requeteAdmin;
  private Long demandeId;

  @BeforeEach
  void preparer() {
    demandes = new FakeDemandeRepository();
    FakeOffreRepository offres = new FakeOffreRepository();
    audit = new FakeAudit();
    controller =
        new AdminDemandeController(
            new ModerationDemandeService(demandes, offres, audit, new TransactionDirecte()));
    requeteAdmin = RequetesDeTest.de(1L, Role.ADMIN);
    Instant maintenant = Instant.now();
    Demande demande =
        new Demande(
            10L,
            7L,
            new LieuDemande(55L, "75011", "Paris"),
            "Fuite",
            "Sous l'evier",
            1L,
            2L,
            NiveauUrgence.NORMALE,
            maintenant.plus(Duration.ofDays(3)),
            maintenant);
    demande.publier(maintenant);
    demandeId = demandes.sauvegarder(demande).getId();
    offres.sauvegarder(
        new Offre(
            demandeId, 5L, 100L, "Joint", 1.0, maintenant.plus(Duration.ofDays(2)), maintenant));
  }

  @Test
  void masquer_puis_demasquer_journalise_chaque_action() {
    DemandeAdminReponse masquee =
        controller.masquer(requeteAdmin, demandeId, new MasquageRequete("Spam"));
    assertThat(masquee.masquee()).isTrue();

    DemandeAdminReponse visible = controller.demasquer(requeteAdmin, demandeId);

    assertThat(visible.masquee()).isFalse();
    assertThat(audit.evenements())
        .extracting(e -> e.action())
        .containsExactly(ActionAudit.DEMANDE_MASQUEE, ActionAudit.DEMANDE_DEMASQUEE);
    assertThat(audit.evenements().getFirst().detail()).isEqualTo(EvenementAudit.MOTIF_FOURNI);
  }

  @Test
  void masquer_sans_corps_et_erreurs() {
    controller.masquer(requeteAdmin, demandeId, null);

    assertThatThrownBy(() -> controller.masquer(requeteAdmin, demandeId, null))
        .isInstanceOf(RegleMetierException.class);
    assertThatThrownBy(() -> controller.demasquer(requeteAdmin, 999L))
        .isInstanceOf(RessourceIntrouvableException.class);
    assertThatThrownBy(() -> controller.listerOffres(null, null, null, 0, 51))
        .isInstanceOf(RegleMetierException.class);
  }

  @Test
  void les_listes_filtrent() {
    assertThat(controller.listerDemandes(StatutDemande.PUBLIEE, 7L, 10L, false, 0, 20).total())
        .isEqualTo(1);
    assertThat(controller.listerDemandes(null, null, null, true, 0, 20).total()).isZero();
    assertThat(controller.listerOffres(StatutOffre.EN_ATTENTE, demandeId, 5L, 0, 20).total())
        .isEqualTo(1);
  }

  @Test
  void les_reponses_ont_exactement_les_champs_attendus() {
    assertThat(noms(DemandeAdminReponse.class))
        .containsExactly(
            "id",
            "clientId",
            "specialiteId",
            "precisionMetier",
            "codePostal",
            "ville",
            "titre",
            "description",
            "budgetMinCentimes",
            "budgetMaxCentimes",
            "urgence",
            "statut",
            "masquee",
            "creeLe");
    assertThat(noms(OffreAdminReponse.class))
        .containsExactly(
            "id",
            "demandeId",
            "artisanId",
            "prixProposeCentimes",
            "description",
            "dureeEstimeeHeures",
            "dateExpiration",
            "statut",
            "creeLe");
  }

  @Test
  void le_json_brut_ne_contient_ni_adresse_ni_coordonnees() {
    JsonMapper json = JsonMapper.builder().build();
    String demandesJson =
        json.writeValueAsString(controller.listerDemandes(null, null, null, null, 0, 20));
    String offresJson = json.writeValueAsString(controller.listerOffres(null, null, null, 0, 20));

    for (String brut : List.of(demandesJson, offresJson)) {
      assertThat(brut).doesNotContain("adresseId", "telephone", "prenom", "email", "siret", "@");
    }
    assertThat(demandesJson).contains("\"ville\":\"Paris\"", "\"clientId\":10");
  }

  private static List<String> noms(Class<? extends Record> type) {
    return Arrays.stream(type.getRecordComponents()).map(RecordComponent::getName).toList();
  }
}
