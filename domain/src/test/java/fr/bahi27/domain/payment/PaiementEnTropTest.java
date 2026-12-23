package fr.bahi27.domain.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class PaiementEnTropTest {

  private static final Instant T0 = Instant.parse("2030-01-01T10:00:00Z");
  private static final PaiementRecu RECU = new PaiementRecu(3L, "cs_2", "pi_2", 45_000, "eur");

  private static PaiementEnTrop releve() {
    return new PaiementEnTrop(
        7L,
        3L,
        RECU,
        PaiementEnTrop.Motif.SECOND_PAIEMENT,
        new PaiementEnTrop.Suivi(PaiementEnTrop.Statut.A_REMBOURSER, 0, T0, null));
  }

  @Test
  void un_paiement_en_trop_releve_attend_son_remboursement() {
    PaiementEnTrop enTrop =
        PaiementEnTrop.relever(3L, RECU, PaiementEnTrop.Motif.MONTANT_INATTENDU, T0);
    assertEquals(PaiementEnTrop.Statut.A_REMBOURSER, enTrop.getStatut());
    assertEquals("pi_2", enTrop.getPaiementExterne());
    assertEquals(45_000, enTrop.getMontantCentimes());
    assertEquals(0, enTrop.getTentatives());
  }

  @Test
  void chaque_essai_de_remboursement_a_sa_propre_cle() {
    PaiementEnTrop enTrop = releve();
    assertEquals("remboursement-en-trop-7-1", enTrop.nouvelleTentative());
    assertEquals("remboursement-en-trop-7-2", enTrop.nouvelleTentative());
    assertEquals(2, enTrop.getTentatives());
  }

  @Test
  void un_paiement_en_trop_rembourse_ne_se_rembourse_plus() {
    PaiementEnTrop enTrop = releve();
    enTrop.constaterRembourse(T0);
    enTrop.constaterRembourse(T0.plusSeconds(5));
    assertEquals(T0, enTrop.getRembourseLe());
    assertThrows(RegleMetierException.class, enTrop::nouvelleTentative);
  }

  @Test
  void seul_le_prix_attendu_en_euros_est_conforme() {
    assertTrue(RECU.estConformeA(45_000));
    assertFalse(RECU.estConformeA(44_999));
    assertFalse(new PaiementRecu(3L, "cs_2", "pi_2", 45_000, "usd").estConformeA(45_000));
  }
}
