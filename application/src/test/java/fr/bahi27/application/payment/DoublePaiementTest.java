package fr.bahi27.application.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.PaiementEnTrop;
import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.PrestataireIndisponibleException;
import fr.bahi27.domain.payment.SessionLue;
import fr.bahi27.domain.payment.SessionPaiement;
import fr.bahi27.domain.payment.StatutPaiement;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Le client ne paie jamais deux fois : et s'il y parvient, l'argent en trop lui est rendu. */
class DoublePaiementTest {

  private final MontagePaiement montage = new MontagePaiement();
  private final FakePaiement prestataire = montage.prestataire;
  private final SessionsPaiement sessions = montage.sessions;
  private final ConfirmationPaiements confirmation = montage.confirmation;
  private Long client;
  private Long missionId;

  @BeforeEach
  void preparer() {
    client = montage.scenario.client.getId();
    missionId = montage.scenario.accepter();
  }

  private PaiementMission paiement() {
    return montage.paiements.trouverParMission(missionId).orElseThrow();
  }

  private List<PaiementEnTrop> enTrop() {
    return confirmation.lister(new PageRequete(0, 20)).elements();
  }

  private long audits(ActionAudit action) {
    return montage.audit.evenements().stream().filter(e -> e.action() == action).count();
  }

  @Test
  void rouvrir_la_page_rend_la_meme_session_tant_qu_elle_est_ouverte() {
    SessionPaiement premiere = sessions.payer(client, missionId);
    SessionPaiement encore = sessions.payer(client, missionId);

    assertEquals(premiere.url(), encore.url());
    assertEquals(1, prestataire.ouvertures.size());
  }

  @Test
  void une_session_expiree_laisse_ouvrir_une_nouvelle_page() {
    sessions.payer(client, missionId);
    prestataire.etatsSessions.put("cs_1", SessionLue.Etat.EXPIREE);

    SessionPaiement nouvelle = sessions.payer(client, missionId);

    assertEquals("https://paiement.test/cs_2", nouvelle.url());
    assertEquals("cs_2", paiement().getSessionExterne());
  }

  @Test
  void deux_clics_simultanes_ne_donnent_qu_une_page_payable() {
    SessionPaiement[] second = new SessionPaiement[1];
    prestataire.pendantOuverture = () -> second[0] = sessions.payer(client, missionId);

    SessionPaiement premier = sessions.payer(client, missionId);

    assertEquals(second[0].url(), premier.url());
    assertEquals(2, prestataire.ouvertures.size());
    assertEquals(List.of("cs_1"), prestataire.expirations);
    assertEquals("cs_2", paiement().getSessionExterne());
  }

  @Test
  void un_paiement_differe_pas_encore_regle_empeche_d_ouvrir_une_autre_page() {
    sessions.payer(client, missionId);
    prestataire.etatsSessions.put("cs_1", SessionLue.Etat.EN_COURS);

    RegleMetierException refus =
        assertThrows(RegleMetierException.class, () -> sessions.payer(client, missionId));

    assertEquals(SessionsPaiement.CONFIRMATION_EN_COURS, refus.getMessage());
    assertEquals(1, prestataire.ouvertures.size());
  }

  @Test
  void une_session_payee_dont_le_webhook_tarde_est_appliquee_au_lieu_d_ouvrir_une_page() {
    sessions.payer(client, missionId);
    prestataire.etatsSessions.put("cs_1", SessionLue.Etat.PAYEE);

    SessionPaiement reprise = sessions.payer(client, missionId);
    montage.reception.recevoir("evt_tardif|PAYE|" + paiement().getId() + "|pi_cs_1", "signe");

    assertTrue(reprise.payee());
    assertEquals(1, prestataire.ouvertures.size());
    assertEquals(StatutPaiement.PAYE, paiement().getStatut());
    assertEquals("pi_cs_1", paiement().getPaiementExterne());
    assertEquals(1, audits(ActionAudit.PAIEMENT_RECU));
    assertTrue(enTrop().isEmpty());
  }

  @Test
  void le_retour_du_client_confirme_le_paiement_sans_attendre_le_webhook() {
    sessions.payer(client, missionId);
    prestataire.etatsSessions.put("cs_1", SessionLue.Etat.PAYEE);

    sessions.verifierRetour(client, missionId);

    assertEquals(StatutPaiement.PAYE, paiement().getStatut());
  }

  @Test
  void le_retour_sur_une_session_encore_ouverte_ne_confirme_rien() {
    sessions.payer(client, missionId);

    sessions.verifierRetour(client, missionId);

    assertEquals(StatutPaiement.EN_ATTENTE, paiement().getStatut());
  }

  @Test
  void le_webhook_arrive_avant_le_retour_sans_double_effet() {
    sessions.payer(client, missionId);
    prestataire.etatsSessions.put("cs_1", SessionLue.Etat.PAYEE);
    montage.reception.recevoir("evt_paye|PAYE|" + paiement().getId() + "|pi_cs_1", "signe");

    sessions.verifierRetour(client, missionId);
    assertThrows(RegleMetierException.class, () -> sessions.payer(client, missionId));

    assertEquals(1, audits(ActionAudit.PAIEMENT_RECU));
    assertTrue(enTrop().isEmpty());
    assertTrue(prestataire.remboursements.isEmpty());
  }

  @Test
  void un_prestataire_muet_au_retour_laisse_le_webhook_confirmer_plus_tard() {
    sessions.payer(client, missionId);
    prestataire.enPanne = true;

    sessions.verifierRetour(client, missionId);

    assertEquals(StatutPaiement.EN_ATTENTE, paiement().getStatut());
  }

  @Test
  void un_second_paiement_reussi_est_rembourse_journalise_et_visible() {
    sessions.payer(client, missionId);
    Long id = paiement().getId();
    montage.reception.recevoir("evt_1|PAYE|" + id + "|pi_1", "signe");

    montage.reception.recevoir("evt_2|PAYE|" + id + "|pi_2", "signe");

    assertEquals("pi_1", paiement().getPaiementExterne());
    assertEquals(List.of("pi_2"), prestataire.remboursements);
    PaiementEnTrop rendu = enTrop().getFirst();
    assertEquals(PaiementEnTrop.Motif.SECOND_PAIEMENT, rendu.getMotif());
    assertEquals(PaiementEnTrop.Statut.REMBOURSE, rendu.getStatut());
    assertEquals(1, audits(ActionAudit.PAIEMENT_EN_TROP_RECU));
    assertEquals(1, audits(ActionAudit.PAIEMENT_EN_TROP_REMBOURSE));
  }

  @Test
  void un_second_paiement_recu_deux_fois_n_est_rembourse_qu_une_fois() {
    sessions.payer(client, missionId);
    Long id = paiement().getId();
    montage.reception.recevoir("evt_1|PAYE|" + id + "|pi_1", "signe");
    montage.reception.recevoir("evt_2|PAYE|" + id + "|pi_2", "signe");

    assertFalse(montage.reception.recevoir("evt_2|PAYE|" + id + "|pi_2", "signe"));
    montage.reception.recevoir("evt_3|PAYE|" + id + "|pi_2", "signe");

    assertEquals(1, enTrop().size());
    assertEquals(List.of("pi_2"), prestataire.remboursements);
  }

  @Test
  void un_remboursement_en_trop_qui_echoue_se_relance_avec_une_nouvelle_cle() {
    sessions.payer(client, missionId);
    Long id = paiement().getId();
    montage.reception.recevoir("evt_1|PAYE|" + id + "|pi_1", "signe");
    prestataire.enPanne = true;
    montage.reception.recevoir("evt_2|PAYE|" + id + "|pi_2", "signe");
    Long enTropId = enTrop().getFirst().getId();
    assertEquals(PaiementEnTrop.Statut.A_REMBOURSER, enTrop().getFirst().getStatut());

    prestataire.enPanne = false;
    PaiementEnTrop rendu = confirmation.rembourser(new Acteur(99L, null), enTropId);

    assertEquals(PaiementEnTrop.Statut.REMBOURSE, rendu.getStatut());
    assertEquals("remboursement-en-trop-" + enTropId + "-2", prestataire.cles.getLast());
    assertEquals(99L, montage.audit.evenements().getLast().acteurId());
    assertThrows(
        RegleMetierException.class, () -> confirmation.rembourser(new Acteur(99L, null), enTropId));
  }

  @Test
  void un_montant_different_du_prix_ne_paie_pas_la_mission_et_est_rembourse() {
    sessions.payer(client, missionId);
    prestataire.montantPaye = 1_000;

    montage.reception.recevoir("evt_1|PAYE|" + paiement().getId() + "|pi_1", "signe");

    assertEquals(StatutPaiement.EN_ATTENTE, paiement().getStatut());
    assertEquals(PaiementEnTrop.Motif.MONTANT_INATTENDU, enTrop().getFirst().getMotif());
    assertEquals(List.of("pi_1"), prestataire.remboursements);
  }

  @Test
  void une_autre_devise_ne_paie_pas_la_mission() {
    sessions.payer(client, missionId);
    prestataire.devisePayee = "usd";
    prestataire.etatsSessions.put("cs_1", SessionLue.Etat.PAYEE);

    SessionPaiement suivante = sessions.payer(client, missionId);

    assertFalse(suivante.payee());
    assertEquals("https://paiement.test/cs_2", suivante.url());
    assertEquals(StatutPaiement.EN_ATTENTE, paiement().getStatut());
    assertEquals(List.of("pi_cs_1"), prestataire.remboursements);
  }

  @Test
  void un_prestataire_en_panne_au_moment_d_expirer_ne_donne_pas_de_seconde_page() {
    prestataire.pendantOuverture =
        () -> {
          sessions.payer(client, missionId);
          prestataire.enPanne = true;
        };

    assertThrows(PrestataireIndisponibleException.class, () -> sessions.payer(client, missionId));
    assertEquals("cs_2", paiement().getSessionExterne());
  }
}
