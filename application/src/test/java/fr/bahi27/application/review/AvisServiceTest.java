package fr.bahi27.application.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.audit.FakeAudit;
import fr.bahi27.application.mission.ScenarioMission;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.review.Avis;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AvisServiceTest {

  private static final PageRequete PAGE = new PageRequete(0, 20);

  private ScenarioMission scenario;
  private FakeAvisRepository avis;
  private FakeAudit audit;
  private AvisService service;
  private ModerationAvisService moderation;
  private Long missionId;

  @BeforeEach
  void preparer() {
    scenario = new ScenarioMission();
    avis = new FakeAvisRepository();
    audit = new FakeAudit();
    service =
        new AvisService(
            avis,
            scenario.profils,
            scenario.participation(),
            scenario.transaction,
            scenario.notifications);
    moderation = new ModerationAvisService(avis, service, audit, scenario.transaction);
    missionId = scenario.accepter();
  }

  @Test
  void le_client_note_l_artisan_une_fois_la_mission_terminee() {
    RegleMetierException avant = assertThrows(RegleMetierException.class, () -> deposer(5, "Bien"));
    assertEquals(AvisService.MISSION_NON_TERMINEE, avant.getMessage());
    terminer();

    Avis depose = deposer(4, " Travail soigne ");

    assertEquals("Travail soigne", depose.getCommentaire());
    assertEquals(4.0, profilArtisan().getNoteMoyenne());
    assertEquals(1, profilArtisan().getNombreAvis());
    assertTrue(service.consulterSien(scenario.client.getId(), missionId).isPresent());
    assertThrows(RegleMetierException.class, () -> deposer(1, null));
  }

  @Test
  void ni_l_artisan_ni_un_autre_client_ne_donnent_d_avis() {
    terminer();
    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.deposer(scenario.autreClient.getId(), missionId, 1, null));
    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.deposer(scenario.artisan.getId(), missionId, 5, null));
    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.consulterSien(scenario.autreClient.getId(), missionId));
    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.deposer(scenario.client.getId(), -1L, 5, null));
  }

  @Test
  void l_artisan_lit_ses_avis_visibles_et_un_compte_sans_profil_n_en_a_aucun() {
    terminer();
    deposer(5, "Parfait");

    assertEquals(1, service.listerRecus(scenario.artisan.getId(), PAGE).total());
    assertEquals(0, service.listerRecus(scenario.autreClient.getId(), PAGE).total());
  }

  @Test
  void un_avis_masque_sort_de_la_note_et_n_est_journalise_qu_une_fois() {
    terminer();
    Avis depose = deposer(1, "Insultant");
    Acteur admin = new Acteur(99L, "203.0.113.9");

    moderation.masquer(admin, depose.getId());
    moderation.masquer(admin, depose.getId());

    assertFalse(avis.trouverParId(depose.getId()).orElseThrow().estVisible());
    assertEquals(0, profilArtisan().getNombreAvis());
    assertEquals(0.0, profilArtisan().getNoteMoyenne());
    assertEquals(0, service.listerRecus(scenario.artisan.getId(), PAGE).total());
    assertEquals(1, moderation.lister(PAGE).total());
    assertEquals(1, audit.evenements().size());
    assertEquals(ActionAudit.AVIS_MASQUE, audit.evenements().getFirst().action());
    assertThrows(RessourceIntrouvableException.class, () -> moderation.masquer(admin, -1L));
  }

  private Avis deposer(int note, String commentaire) {
    return service.deposer(scenario.client.getId(), missionId, note, commentaire);
  }

  private void terminer() {
    Long artisanId = scenario.artisan.getId();
    scenario.artisanService.planifier(artisanId, missionId, Instant.now().plusSeconds(3600));
    scenario.artisanService.demarrer(artisanId, missionId);
    scenario.artisanService.terminer(artisanId, missionId);
  }

  private ProfilArtisan profilArtisan() {
    return scenario.profils.trouverParUtilisateur(scenario.artisan.getId()).orElseThrow();
  }
}
