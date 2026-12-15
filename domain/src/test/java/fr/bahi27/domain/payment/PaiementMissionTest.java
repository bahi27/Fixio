package fr.bahi27.domain.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class PaiementMissionTest {

  private static final Instant T0 = Instant.parse("2030-01-01T10:00:00Z");
  private static final Instant T1 = T0.plusSeconds(60);

  private static PaiementMission demande() {
    return PaiementMission.demander(4L, 1L, 2L, 12_000, T0);
  }

  private static PaiementMission paye() {
    PaiementMission paiement = demande();
    paiement.confirmerPaye("pi_1", T1);
    return paiement;
  }

  @Test
  void un_paiement_demande_attend_et_n_a_pas_de_reference_externe() {
    PaiementMission paiement = demande();
    assertEquals(StatutPaiement.EN_ATTENTE, paiement.getStatut());
    assertNull(paiement.getPaiementExterne());
    assertFalse(paiement.estPaye());
    paiement.ouvrirSession("cs_1");
    paiement.ouvrirSession("cs_2");
    assertEquals("cs_2", paiement.getSessionExterne());
  }

  @Test
  void un_montant_nul_ou_une_reference_absente_sont_refuses() {
    assertThrows(RegleMetierException.class, () -> PaiementMission.demander(4L, 1L, 2L, 0, T0));
    assertThrows(RegleMetierException.class, () -> PaiementMission.demander(null, 1L, 2L, 100, T0));
    assertThrows(RegleMetierException.class, () -> PaiementMission.demander(4L, null, 2L, 100, T0));
    assertThrows(RegleMetierException.class, () -> PaiementMission.demander(4L, 1L, null, 100, T0));
  }

  @Test
  void la_confirmation_rejouee_ne_change_rien() {
    PaiementMission paiement = paye();
    paiement.confirmerPaye("pi_2", T1.plusSeconds(5));
    assertEquals("pi_1", paiement.getPaiementExterne());
    assertEquals(T1, paiement.getPayeLe());
    assertThrows(RegleMetierException.class, () -> paiement.ouvrirSession("cs_3"));
  }

  @Test
  void le_client_libere_un_paiement_recu_mais_pas_pendant_un_litige() {
    assertThrows(RegleMetierException.class, () -> demande().libererParLeClient(T1));
    PaiementMission paiement = paye();
    paiement.signalerLitige(T1);
    paiement.signalerLitige(T1.plusSeconds(9));
    assertEquals(T1, paiement.getLitigeLe());
    assertTrue(paiement.estEnLitige());
    assertThrows(RegleMetierException.class, () -> paiement.libererParLeClient(T1));

    paiement.liberer(T1);

    assertEquals(StatutPaiement.LIBERE, paiement.getStatut());
    assertEquals(T1, paiement.getClotureLe());
    assertTrue(paiement.estLibere());
    assertThrows(RegleMetierException.class, () -> paiement.liberer(T1));
  }

  @Test
  void un_paiement_libere_reste_remboursable_avant_le_transfert_mais_pas_un_rembourse() {
    PaiementMission paiement = paye();
    paiement.liberer(T1);
    assertTrue(paiement.estRemboursable());

    paiement.rembourser(T1.plusSeconds(1));

    assertEquals(StatutPaiement.REMBOURSE, paiement.getStatut());
    assertFalse(paiement.estRemboursable());
    assertThrows(RegleMetierException.class, () -> paiement.rembourser(T1));
    assertThrows(RegleMetierException.class, () -> demande().rembourser(T1));
  }

  @Test
  void un_remboursement_constate_sur_un_paiement_libere_le_clot() {
    PaiementMission paiement = paye();
    paiement.liberer(T1);
    paiement.constaterRembourse(T1.plusSeconds(2));
    assertEquals(StatutPaiement.REMBOURSE, paiement.getStatut());
    assertEquals(T1.plusSeconds(2), paiement.getClotureLe());
  }

  @Test
  void un_remboursement_constate_clot_un_paiement_recu_et_seulement_lui() {
    PaiementMission paiement = paye();
    paiement.constaterRembourse(T1);
    assertEquals(StatutPaiement.REMBOURSE, paiement.getStatut());
    paiement.constaterRembourse(T1.plusSeconds(1));
    assertEquals(T1, paiement.getClotureLe());

    PaiementMission enAttente = demande();
    enAttente.constaterRembourse(T1);
    assertEquals(StatutPaiement.EN_ATTENTE, enAttente.getStatut());
    paye().libererParLeClient(T1);
  }
}
