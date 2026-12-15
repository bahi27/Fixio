package fr.bahi27.application.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.audit.FakeAudit;
import fr.bahi27.application.mission.MissionArtisanService;
import fr.bahi27.application.mission.MissionClientService;
import fr.bahi27.application.mission.ReglesPaiement;
import fr.bahi27.application.mission.ScenarioMission;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.payment.FiltrePaiements;
import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.PrestataireIndisponibleException;
import fr.bahi27.domain.payment.SessionPaiement;
import fr.bahi27.domain.payment.StatutPaiement;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SequestreServiceTest {

  private final MontagePaiement montage = new MontagePaiement();
  private final ScenarioMission scenario = montage.scenario;
  private final FakePaiementMissionRepository paiements = montage.paiements;
  private final FakePaiement prestataire = montage.prestataire;
  private final FakeAudit audit = montage.audit;
  private final RemboursementPaiements remboursements = montage.remboursements;
  private final ReceptionEvenementsPaiement reception = montage.reception;
  private final AdministrationPaiementsService administration = montage.administration;
  private final SequestreService sequestre = montage.sequestre;
  private Long client;
  private Long artisan;
  private Long missionId;

  @BeforeEach
  void preparer() {
    client = scenario.client.getId();
    artisan = scenario.artisan.getId();
    missionId = scenario.accepter();
  }

  private ReglesPaiement regles() {
    return montage.regles();
  }

  private Long paye() {
    sequestre.payer(client, missionId);
    Long id = paiements.trouverParMission(missionId).orElseThrow().getId();
    reception.recevoir("evt_paye|PAYE|" + id + "|pi_1", "signe");
    return id;
  }

  @Test
  void le_client_paie_le_prix_de_la_mission_sur_la_page_du_prestataire() {
    SessionPaiement session = sequestre.payer(client, missionId);

    assertEquals("https://paiement.test/cs_1", session.url());
    assertEquals(45_000L, prestataire.ouvertures.getFirst().montantCentimes());
    assertEquals(
        "https://fixio.test/missions/" + missionId + "?paiement=retour",
        prestataire.ouvertures.getFirst().urlRetour());
    PaiementMission enAttente = sequestre.consulterPourClient(client, missionId).paiement();
    assertEquals(StatutPaiement.EN_ATTENTE, enAttente.getStatut());
    assertEquals("cs_1", enAttente.getSessionExterne());
    sequestre.payer(client, missionId);
    assertEquals("cs_2", paiements.trouverParMission(missionId).orElseThrow().getSessionExterne());
  }

  @Test
  void autrui_ne_paie_ni_ne_lit_le_paiement_et_un_paiement_recu_ne_se_refait_pas() {
    Long intrus = scenario.autreClient.getId();
    assertThrows(RessourceIntrouvableException.class, () -> sequestre.payer(intrus, missionId));
    assertThrows(
        RessourceIntrouvableException.class,
        () -> sequestre.consulterPourArtisan(scenario.autreArtisan.getId(), missionId));
    paye();
    assertThrows(RegleMetierException.class, () -> sequestre.payer(client, missionId));
    assertTrue(sequestre.consulterPourArtisan(artisan, missionId).paiement().estPaye());
    assertEquals(1, sequestre.listerPourArtisan(artisan, new PageRequete(0, 20)).total());
  }

  @Test
  void avant_tout_paiement_le_suivi_dit_seulement_si_l_artisan_peut_recevoir_des_fonds() {
    SuiviPaiement suivi = sequestre.consulterPourClient(client, missionId);
    assertEquals(null, suivi.paiement());
    assertEquals(null, suivi.versement());
    assertFalse(suivi.compteArtisanActif());
    assertEquals(0, sequestre.listerVersementsPourArtisan(artisan, new PageRequete(0, 20)).total());
    assertEquals(0, sequestre.listerVersementsPourArtisan(client, new PageRequete(0, 20)).total());
  }

  @Test
  void sans_prestataire_actif_rien_n_est_exige_et_rien_ne_se_paie() {
    prestataire.actif = false;
    sequestre.exigerPaye(missionId);
    remboursements.apresAnnulation(missionId);
    assertThrows(RegleMetierException.class, () -> sequestre.payer(client, missionId));
  }

  @Test
  void l_artisan_ne_commence_qu_une_mission_payee() {
    MissionArtisanService artisanService = scenario.artisanAvec(regles());
    artisanService.planifier(artisan, missionId, Instant.now().plus(1, ChronoUnit.DAYS));
    assertThrows(RegleMetierException.class, () -> artisanService.demarrer(artisan, missionId));
    paye();
    artisanService.demarrer(artisan, missionId);
    artisanService.terminer(artisan, missionId);

    PaiementMission libere = sequestre.confirmerFin(new Acteur(client, null), missionId);

    assertEquals(StatutPaiement.LIBERE, libere.getStatut());
    assertThrows(
        RegleMetierException.class,
        () -> sequestre.confirmerFin(new Acteur(client, null), missionId));
  }

  @Test
  void la_fin_ne_se_confirme_ni_avant_la_fin_ni_sans_paiement() {
    assertThrows(
        RegleMetierException.class,
        () -> sequestre.confirmerFin(new Acteur(client, null), missionId));
    MissionArtisanService artisanService = scenario.artisanAvec(ReglesPaiement.AUCUNE);
    artisanService.planifier(artisan, missionId, Instant.now().plus(1, ChronoUnit.DAYS));
    artisanService.demarrer(artisan, missionId);
    artisanService.terminer(artisan, missionId);
    assertThrows(
        RegleMetierException.class,
        () -> sequestre.confirmerFin(new Acteur(client, null), missionId));
  }

  @Test
  void une_annulation_rembourse_le_paiement_recu_une_seule_fois() {
    Long id = paye();
    MissionClientService clientService = scenario.clientAvec(regles());

    clientService.annuler(client, missionId);

    assertEquals(StatutPaiement.REMBOURSE, paiements.trouverParId(id).orElseThrow().getStatut());
    assertEquals(java.util.List.of("remboursement-" + id), prestataire.cles);
    remboursements.apresAnnulation(missionId);
    assertEquals(1, prestataire.cles.size());
  }

  @Test
  void un_remboursement_en_panne_laisse_le_paiement_recu_pour_l_administration() {
    Long id = paye();
    prestataire.enPanne = true;
    scenario.clientAvec(regles()).annuler(client, missionId);
    assertTrue(paiements.trouverParId(id).orElseThrow().estPaye());
    Acteur admin = new Acteur(99L, "203.0.113.9");
    assertThrows(
        PrestataireIndisponibleException.class, () -> administration.rembourser(admin, id));

    prestataire.enPanne = false;
    administration.rembourser(admin, id);

    assertEquals(StatutPaiement.REMBOURSE, paiements.trouverParId(id).orElseThrow().getStatut());
    assertEquals(ActionAudit.PAIEMENT_REMBOURSE, audit.evenements().getLast().action());
    assertEquals(99L, audit.evenements().getLast().acteurId());
    assertThrows(RegleMetierException.class, () -> administration.rembourser(admin, id));
  }

  @Test
  void les_evenements_sont_signes_traites_une_fois_et_un_litige_bloque_le_client() {
    assertThrows(RegleMetierException.class, () -> reception.recevoir("x|PAYE||", "faux"));
    Long id = paye();
    assertFalse(reception.recevoir("evt_paye|PAYE|" + id + "|pi_2", "signe"));
    assertEquals("pi_1", paiements.trouverParId(id).orElseThrow().getPaiementExterne());
    assertTrue(reception.recevoir("evt_litige|LITIGE||pi_1", "signe"));
    assertTrue(reception.recevoir("evt_autre|IGNORE||", "signe"));
    assertTrue(reception.recevoir("evt_inconnu|LITIGE||pi_inconnu", "signe"));
    assertTrue(paiements.trouverParId(id).orElseThrow().estEnLitige());
    FiltrePaiements litiges = new FiltrePaiements(null, true);
    assertEquals(1, administration.lister(litiges, new PageRequete(0, 20)).total());

    PaiementMission libere = administration.liberer(new Acteur(99L, null), id);

    assertEquals(StatutPaiement.LIBERE, libere.getStatut());
    assertTrue(
        audit.evenements().stream().anyMatch(e -> e.action() == ActionAudit.PAIEMENT_LIBERE));
    assertThrows(
        RessourceIntrouvableException.class,
        () -> administration.liberer(new Acteur(99L, null), 999L));
  }

  @Test
  void un_remboursement_constate_chez_le_prestataire_clot_le_paiement() {
    Long id = paye();
    reception.recevoir("evt_rembourse|REMBOURSE||pi_1", "signe");
    assertEquals(StatutPaiement.REMBOURSE, paiements.trouverParId(id).orElseThrow().getStatut());
  }

  @Test
  void la_simulation_accepte_le_paiement_sans_redirection() {
    prestataire.simulation = true;
    sequestre.payer(client, missionId);
    assertTrue(paiements.trouverParMission(missionId).orElseThrow().estPaye());
    assertEquals(ActionAudit.PAIEMENT_RECU, audit.evenements().getLast().action());
  }
}
