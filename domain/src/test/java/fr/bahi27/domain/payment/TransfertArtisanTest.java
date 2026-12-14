package fr.bahi27.domain.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class TransfertArtisanTest {

  private static final Instant T0 = Instant.parse("2030-01-01T10:00:00Z");
  private static final Instant T1 = T0.plusSeconds(60);

  private static TransfertArtisan prepare() {
    PaiementMission paiement =
        new PaiementMission(
            new PaiementMission.Reference(3L, 4L, 1L, 2L, 12_345),
            StatutPaiement.LIBERE,
            new PaiementMission.Externe("cs_1", "pi_1"),
            new PaiementMission.Dates(T0, T0, null, T0));
    return TransfertArtisan.preparer(paiement, new Commission(10), T0);
  }

  @Test
  void un_transfert_prepare_attend_le_compte_avec_les_montants_calcules() {
    TransfertArtisan transfert = prepare();
    assertEquals(StatutTransfert.EN_ATTENTE_COMPTE, transfert.getStatut());
    assertEquals(3L, transfert.getPaiementId());
    assertEquals(4L, transfert.getMissionId());
    assertEquals(2L, transfert.getProfilArtisanId());
    assertEquals(12_345, transfert.getMontantBrutCentimes());
    assertEquals(1_234, transfert.getCommissionCentimes());
    assertEquals(11_111, transfert.getMontantNetCentimes());
    assertEquals(0, transfert.getTentatives());
    assertTrue(transfert.estOuvert());
  }

  @Test
  void une_tentative_reservee_reussit_et_un_evenement_rejoue_ne_change_rien() {
    TransfertArtisan transfert = prepare();
    transfert.reserver(T1);
    assertEquals(StatutTransfert.EN_COURS, transfert.getStatut());
    assertEquals(1, transfert.getTentatives());
    assertEquals(T1, transfert.getTenteLe());

    transfert.reussir("tr_1", T1);
    transfert.reussir("tr_2", T1.plusSeconds(5));

    assertEquals(StatutTransfert.EFFECTUE, transfert.getStatut());
    assertEquals("tr_1", transfert.getTransfertExterne());
    assertEquals(T1, transfert.getClotureLe());
    assertFalse(transfert.estOuvert());
    transfert.exigerEffectue();
    assertThrows(RegleMetierException.class, () -> transfert.reserver(T1));
    assertThrows(RegleMetierException.class, () -> transfert.abandonner(T1));
  }

  @Test
  void un_echec_demande_une_relance_et_garde_un_motif_court() {
    TransfertArtisan transfert = prepare();
    transfert.echouer("ignore hors tentative", T1);
    assertEquals(StatutTransfert.EN_ATTENTE_COMPTE, transfert.getStatut());
    transfert.reserver(T1);

    transfert.echouer("x".repeat(300), T1.plusSeconds(1));

    assertEquals(StatutTransfert.A_RELANCER, transfert.getStatut());
    assertEquals(TransfertArtisan.LONGUEUR_MAX_ERREUR, transfert.getDerniereErreur().length());
    transfert.reserver(T1.plusSeconds(2));
    assertEquals(2, transfert.getTentatives());
    transfert.echouer(null, T1.plusSeconds(3));
    assertNull(transfert.getDerniereErreur());
    transfert.autoriserRelance();
    assertEquals(0, transfert.getTentatives());
  }

  @Test
  void un_compte_inactif_au_moment_de_l_appel_remet_le_transfert_en_attente() {
    TransfertArtisan transfert = prepare();
    transfert.attendreCompte();
    assertEquals(StatutTransfert.EN_ATTENTE_COMPTE, transfert.getStatut());
    transfert.reserver(T1);
    transfert.attendreCompte();
    assertEquals(StatutTransfert.EN_ATTENTE_COMPTE, transfert.getStatut());
  }

  @Test
  void un_remboursement_abandonne_le_transfert_sauf_pendant_un_appel() {
    TransfertArtisan transfert = prepare();
    transfert.reserver(T1);
    assertThrows(RegleMetierException.class, () -> transfert.abandonner(T1));
    transfert.echouer("PrestataireIndisponibleException", T1);

    transfert.abandonner(T1.plusSeconds(1));
    transfert.abandonner(T1.plusSeconds(9));

    assertEquals(StatutTransfert.ANNULE, transfert.getStatut());
    assertEquals(T1.plusSeconds(1), transfert.getClotureLe());
    assertThrows(RegleMetierException.class, () -> transfert.reserver(T1));
    assertThrows(RegleMetierException.class, transfert::autoriserRelance);
    assertThrows(RegleMetierException.class, transfert::exigerEffectue);
    transfert.reussir("tr_tardif", T1);
    assertEquals(StatutTransfert.ANNULE, transfert.getStatut());
  }

  @Test
  void l_annulation_constatee_ne_vise_qu_un_transfert_effectue() {
    TransfertArtisan enAttente = prepare();
    enAttente.constaterAnnule(T1);
    assertEquals(StatutTransfert.EN_ATTENTE_COMPTE, enAttente.getStatut());

    TransfertArtisan effectue = prepare();
    effectue.reserver(T1);
    effectue.reussir("tr_1", T1);
    effectue.constaterAnnule(T1.plusSeconds(1));
    assertEquals(StatutTransfert.ANNULE, effectue.getStatut());
  }

  @Test
  void des_references_ou_des_montants_incoherents_sont_refuses() {
    assertThrows(RegleMetierException.class, () -> reconstituer(null, 100, 10));
    assertThrows(RegleMetierException.class, () -> reconstituer(3L, 100, 100));
    assertThrows(RegleMetierException.class, () -> reconstituer(3L, 100, -1));
    assertEquals(90, reconstituer(3L, 100, 10).getMontantNetCentimes());
  }

  private static TransfertArtisan reconstituer(Long paiementId, long brut, long commission) {
    return new TransfertArtisan(
        new TransfertArtisan.Reference(1L, paiementId, 4L, 2L),
        new TransfertArtisan.Montants(brut, commission),
        new TransfertArtisan.Suivi(StatutTransfert.EFFECTUE, "tr", 1, null),
        new TransfertArtisan.Dates(T0, null, null));
  }
}
