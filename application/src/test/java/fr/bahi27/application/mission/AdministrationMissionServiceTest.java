package fr.bahi27.application.mission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.audit.FakeAudit;
import fr.bahi27.application.request.AttributionService;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.mission.FiltreMissions;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.domain.request.StatutDemande;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AdministrationMissionServiceTest {

  private static final Acteur ADMIN = new Acteur(1L, "198.51.100.1");

  private ScenarioMission scenario;
  private FakeAudit audit;
  private AdministrationMissionService service;
  private Long missionId;

  @BeforeEach
  void preparer() {
    scenario = new ScenarioMission();
    audit = new FakeAudit();
    service =
        new AdministrationMissionService(
            scenario.missions,
            new AttributionService(scenario.demandes, scenario.offres),
            audit,
            scenario.transaction,
            scenario.notifications,
            ReglesPaiement.AUCUNE);
    missionId = scenario.accepter();
  }

  @Test
  void annule_avec_motif_libere_la_demande_et_journalise_en_une_transaction() {
    int avant = scenario.transaction.nombreAppels();

    Mission annulee = service.annuler(ADMIN, missionId, "Litige entre les parties");

    assertEquals(avant + 1, scenario.transaction.nombreAppels());
    assertEquals(StatutMission.ANNULEE, annulee.getStatut());
    assertEquals("Litige entre les parties", annulee.getMotifAnnulation());
    assertEquals(
        StatutDemande.ANNULEE,
        scenario.demandes.trouverParId(scenario.demandeId).orElseThrow().getStatut());
    EvenementAudit evenement = audit.evenements().getFirst();
    assertEquals(ActionAudit.MISSION_ANNULEE, evenement.action());
    assertEquals(missionId, evenement.cibleId());
    assertEquals(EvenementAudit.MOTIF_FOURNI, evenement.detail());
  }

  @Test
  void refuse_sans_motif_une_mission_terminee_ou_inconnue_sans_rien_journaliser() {
    assertThrows(RegleMetierException.class, () -> service.annuler(ADMIN, missionId, " "));
    service.annuler(ADMIN, missionId, "Litige entre les parties");
    assertThrows(
        RegleMetierException.class, () -> service.annuler(ADMIN, missionId, "Encore une fois"));
    assertThrows(
        RessourceIntrouvableException.class, () -> service.annuler(ADMIN, 999L, "Motif valable"));
    assertEquals(1, audit.evenements().size());
  }

  @Test
  void liste_filtree_par_statut() {
    PageRequete page = new PageRequete(0, 20);

    assertEquals(1, service.lister(null, page).total());
    assertEquals(0, service.lister(new FiltreMissions(StatutMission.TERMINEE, null), page).total());
    assertTrue(
        service.lister(new FiltreMissions(null, scenario.offreId), page).elements().stream()
            .allMatch(m -> m.getId().equals(missionId)));
  }
}
