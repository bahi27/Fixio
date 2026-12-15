package fr.bahi27.application.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.mission.MissionArtisanService;
import fr.bahi27.application.mission.ScenarioMission;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.payment.CompteVersement;
import fr.bahi27.domain.payment.EtatCompteVersement;
import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.StatutPaiement;
import fr.bahi27.domain.payment.StatutTransfert;
import fr.bahi27.domain.payment.TransfertArtisan;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class VersementServiceTest {

  private static final PageRequete PREMIERE = new PageRequete(0, 20);
  private static final Acteur ADMIN = new Acteur(99L, "203.0.113.9");

  private final MontagePaiement montage = new MontagePaiement();
  private final ScenarioMission scenario = montage.scenario;
  private final VersementService versements = montage.versements;
  private Long missionId;
  private Long profilId;

  @BeforeEach
  void preparer() {
    missionId = scenario.accepter();
    profilId = scenario.profilService.consulterHabilitation(scenario.artisan.getId()).profilId();
  }

  private void compteActif() {
    CompteVersement compte = CompteVersement.ouvrir(profilId, "acct_artisan", Instant.now());
    compte.changerEtat(EtatCompteVersement.ACTIF, Instant.now());
    montage.comptes.sauvegarder(compte);
  }

  /** Mission payee, faite, terminee : le paiement attend la confirmation du client. */
  private Long payeEtTerminee() {
    montage.sequestre.payer(scenario.client.getId(), missionId);
    Long id = montage.paiements.trouverParMission(missionId).orElseThrow().getId();
    montage.reception.recevoir("evt_paye|PAYE|" + id + "|pi_1", "signe");
    MissionArtisanService artisan = scenario.artisanAvec(montage.regles());
    Long artisanId = scenario.artisan.getId();
    artisan.planifier(artisanId, missionId, Instant.now().plus(1, ChronoUnit.DAYS));
    artisan.demarrer(artisanId, missionId);
    artisan.terminer(artisanId, missionId);
    return id;
  }

  private Long confirmerFin() {
    Long paiementId = payeEtTerminee();
    montage.sequestre.confirmerFin(new Acteur(scenario.client.getId(), null), missionId);
    return paiementId;
  }

  private TransfertArtisan transfert(Long paiementId) {
    return montage.transferts.trouverParPaiement(paiementId).orElseThrow();
  }

  @Test
  void la_fin_confirmee_transfere_le_montant_moins_la_commission_au_compte_actif() {
    compteActif();
    Long paiementId = confirmerFin();

    TransfertArtisan fait = transfert(paiementId);
    assertEquals(StatutTransfert.EFFECTUE, fait.getStatut());
    assertEquals(4_500, fait.getCommissionCentimes());
    assertEquals(40_500, fait.getMontantNetCentimes());
    assertEquals("tr_" + fait.getId(), fait.getTransfertExterne());
    var demande = montage.prestataire.transferts.getFirst();
    assertEquals("acct_artisan", demande.compteExterne());
    assertEquals("pi_1", demande.paiementExterne());
    assertEquals(40_500, demande.montantCentimes());
    assertTrue(montage.prestataire.cles.contains("transfert-" + fait.getId()));
    assertEquals(
        List.of(
            ActionAudit.PAIEMENT_RECU,
            ActionAudit.PAIEMENT_LIBERE,
            ActionAudit.VERSEMENT_PREVU,
            ActionAudit.VERSEMENT_EFFECTUE),
        montage.audit.evenements().stream().map(e -> e.action()).toList());
  }

  @Test
  void le_client_et_l_artisan_suivent_le_versement_sans_rien_d_autre() {
    compteActif();
    confirmerFin();

    SuiviPaiement client =
        montage.sequestre.consulterPourClient(scenario.client.getId(), missionId);
    SuiviPaiement artisan =
        montage.sequestre.consulterPourArtisan(scenario.artisan.getId(), missionId);

    assertEquals(StatutTransfert.EFFECTUE, client.versement());
    assertTrue(client.compteArtisanActif());
    assertEquals(StatutPaiement.LIBERE, artisan.paiement().getStatut());
  }

  @Test
  void sans_compte_actif_les_fonds_attendent_puis_partent_a_l_activation() {
    Long paiementId = confirmerFin();
    assertEquals(StatutTransfert.EN_ATTENTE_COMPTE, transfert(paiementId).getStatut());
    assertTrue(montage.prestataire.transferts.isEmpty());
    SuiviPaiement suivi = montage.sequestre.consulterPourClient(scenario.client.getId(), missionId);
    assertFalse(suivi.compteArtisanActif());
    assertEquals(0, versements.reprendre());

    compteActif();

    assertEquals(1, versements.reprendre());
    assertEquals(StatutTransfert.EFFECTUE, transfert(paiementId).getStatut());
  }

  @Test
  void un_echec_est_repris_avec_la_meme_cle_d_idempotence() {
    compteActif();
    montage.prestataire.transfertEnPanne = true;
    Long paiementId = confirmerFin();

    TransfertArtisan echoue = transfert(paiementId);
    assertEquals(StatutTransfert.A_RELANCER, echoue.getStatut());
    assertEquals(1, echoue.getTentatives());
    assertEquals("PrestataireIndisponibleException", echoue.getDerniereErreur());
    assertEquals(ActionAudit.VERSEMENT_ECHOUE, montage.audit.evenements().getLast().action());

    montage.prestataire.transfertEnPanne = false;
    versements.reprendre();

    assertEquals(StatutTransfert.EFFECTUE, transfert(paiementId).getStatut());
    assertEquals(2, transfert(paiementId).getTentatives());
    assertEquals(
        2, montage.prestataire.cles.stream().filter(c -> c.startsWith("transfert-")).count());
  }

  @Test
  void au_dela_du_plafond_seule_l_administration_relance() {
    compteActif();
    montage.prestataire.transfertEnPanne = true;
    Long paiementId = confirmerFin();
    for (int essai = 1; essai < VersementService.TENTATIVES_MAX; essai++) {
      versements.reprendre();
    }
    assertEquals(VersementService.TENTATIVES_MAX, transfert(paiementId).getTentatives());
    assertEquals(0, versements.reprendre());

    montage.prestataire.transfertEnPanne = false;
    TransfertArtisan relance = versements.relancer(ADMIN, transfert(paiementId).getId());

    assertEquals(StatutTransfert.EFFECTUE, relance.getStatut());
    assertTrue(
        montage.audit.evenements().stream()
            .anyMatch(e -> e.action() == ActionAudit.VERSEMENT_RELANCE && e.acteurId() == 99L));
    assertThrows(RessourceIntrouvableException.class, () -> versements.relancer(ADMIN, 404L));
    assertThrows(RegleMetierException.class, () -> versements.relancer(ADMIN, relance.getId()));
  }

  @Test
  void un_remboursement_avant_le_transfert_l_abandonne_pour_toujours() {
    Long paiementId = confirmerFin();

    PaiementMission rembourse = montage.administration.rembourser(ADMIN, paiementId);

    assertEquals(StatutPaiement.REMBOURSE, rembourse.getStatut());
    assertEquals(StatutTransfert.ANNULE, transfert(paiementId).getStatut());
    assertTrue(montage.prestataire.cles.contains("remboursement-" + paiementId));
    compteActif();
    assertEquals(0, versements.reprendre());
    assertTrue(montage.prestataire.transferts.isEmpty());
  }

  @Test
  void apres_le_transfert_il_faut_l_annuler_avant_de_rembourser() {
    compteActif();
    Long paiementId = confirmerFin();
    Long transfertId = transfert(paiementId).getId();
    assertThrows(
        RegleMetierException.class, () -> montage.administration.rembourser(ADMIN, paiementId));

    TransfertArtisan annule = versements.annuler(ADMIN, transfertId);

    assertEquals(StatutTransfert.ANNULE, annule.getStatut());
    assertEquals(List.of("tr_" + transfertId), montage.prestataire.annulations);
    assertTrue(montage.prestataire.cles.contains("annulation-transfert-" + transfertId));
    assertThrows(RegleMetierException.class, () -> versements.annuler(ADMIN, transfertId));
    montage.administration.rembourser(ADMIN, paiementId);
    assertEquals(
        StatutPaiement.REMBOURSE,
        montage.paiements.trouverParId(paiementId).orElseThrow().getStatut());
  }

  @Test
  void l_administration_libere_un_paiement_en_litige_et_le_transfert_suit() {
    compteActif();
    Long paiementId = payeEtTerminee();
    montage.reception.recevoir("evt_litige|LITIGE||pi_1", "signe");
    assertThrows(
        RegleMetierException.class,
        () -> montage.sequestre.confirmerFin(new Acteur(scenario.client.getId(), null), missionId));

    montage.administration.liberer(ADMIN, paiementId);

    assertEquals(StatutTransfert.EFFECTUE, transfert(paiementId).getStatut());
  }

  @Test
  void un_litige_ouvert_apres_la_liberation_retient_le_transfert_jusqu_a_l_administration() {
    Long paiementId = confirmerFin();
    montage.reception.recevoir("evt_litige|LITIGE||pi_1", "signe");
    compteActif();

    versements.reprendre();
    assertTrue(montage.prestataire.transferts.isEmpty());
    assertEquals(StatutTransfert.EN_ATTENTE_COMPTE, transfert(paiementId).getStatut());

    versements.relancer(ADMIN, transfert(paiementId).getId());
    assertEquals(StatutTransfert.EFFECTUE, transfert(paiementId).getStatut());
  }

  @Test
  void les_evenements_rattrapent_un_transfert_fait_mais_pas_enregistre_puis_son_annulation() {
    compteActif();
    montage.prestataire.transfertEnPanne = true;
    Long paiementId = confirmerFin();
    Long transfertId = transfert(paiementId).getId();

    montage.reception.recevoir("evt_t1|TRANSFERT_CREE|||||tr_rattrape|" + transfertId, "signe");

    assertEquals("tr_rattrape", transfert(paiementId).getTransfertExterne());
    assertEquals(StatutTransfert.EFFECTUE, transfert(paiementId).getStatut());
    montage.reception.recevoir("evt_t2|TRANSFERT_ANNULE|||||tr_rattrape|", "signe");
    assertEquals(StatutTransfert.ANNULE, transfert(paiementId).getStatut());
    montage.reception.recevoir("evt_t3|TRANSFERT_CREE|||||tr_inconnu|", "signe");
  }

  @Test
  void un_remboursement_constate_chez_le_prestataire_abandonne_le_transfert_qui_attend() {
    Long paiementId = confirmerFin();

    montage.reception.recevoir("evt_r|REMBOURSE||pi_1", "signe");

    assertEquals(StatutTransfert.ANNULE, transfert(paiementId).getStatut());
    assertEquals(
        StatutPaiement.REMBOURSE,
        montage.paiements.trouverParId(paiementId).orElseThrow().getStatut());
  }

  @Test
  void un_remboursement_constate_apres_le_transfert_laisse_le_versement_a_l_administration() {
    compteActif();
    Long paiementId = confirmerFin();

    montage.reception.recevoir("evt_r|REMBOURSE||pi_1", "signe");

    assertEquals(StatutTransfert.EFFECTUE, transfert(paiementId).getStatut());
    assertEquals(
        StatutPaiement.REMBOURSE,
        montage.paiements.trouverParId(paiementId).orElseThrow().getStatut());
  }

  @Test
  void une_reservation_perimee_est_reprise_et_une_recente_ne_l_est_pas() {
    compteActif();
    montage.prestataire.transfertEnPanne = true;
    Long paiementId = confirmerFin();
    TransfertArtisan bloque = transfert(paiementId);
    bloque.reserver(Instant.now().minus(VersementService.RESERVATION_PERIMEE).minusSeconds(1));
    montage.transferts.sauvegarder(bloque);
    montage.prestataire.transfertEnPanne = false;

    assertEquals(1, versements.reprendre());

    assertEquals(StatutTransfert.EFFECTUE, transfert(paiementId).getStatut());
  }

  @Test
  void un_artisan_ne_voit_que_ses_versements_et_l_administration_filtre_par_statut() {
    compteActif();
    confirmerFin();
    Long autreProfil =
        scenario.profilService.consulterHabilitation(scenario.autreArtisan.getId()).profilId();

    assertEquals(1, versements.listerPourArtisan(profilId, PREMIERE).total());
    assertEquals(0, versements.listerPourArtisan(autreProfil, PREMIERE).total());
    assertEquals(0, versements.listerPourArtisan(null, PREMIERE).total());
    assertEquals(1, versements.lister(StatutTransfert.EFFECTUE, PREMIERE).total());
    assertEquals(0, versements.lister(StatutTransfert.A_RELANCER, PREMIERE).total());
  }

  @Test
  void sans_prestataire_actif_aucun_transfert_n_est_prepare() {
    Long paiementId = payeEtTerminee();
    montage.prestataire.actif = false;
    montage.sequestre.confirmerFin(new Acteur(scenario.client.getId(), null), missionId);
    assertTrue(montage.transferts.trouverParPaiement(paiementId).isEmpty());
    SuiviPaiement suivi = montage.sequestre.consulterPourClient(scenario.client.getId(), missionId);
    assertNull(suivi.versement());
  }
}
