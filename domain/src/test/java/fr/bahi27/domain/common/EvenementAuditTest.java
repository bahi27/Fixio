package fr.bahi27.domain.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class EvenementAuditTest {

  private static final Instant MAINTENANT = Instant.parse("2026-12-13T10:00:00Z");

  @Test
  void un_nouvel_evenement_reprend_l_acteur_et_sa_cible() {
    EvenementAudit evenement =
        EvenementAudit.nouveau(
            new Acteur(7L, "203.0.113.5"),
            ActionAudit.UTILISATEUR_SUSPENDU,
            42L,
            "  abus  ",
            MAINTENANT);

    assertNull(evenement.id());
    assertEquals(7L, evenement.acteurId());
    assertEquals("203.0.113.5", evenement.adresseIp());
    assertEquals(CibleAudit.UTILISATEUR, evenement.cible());
    assertEquals(42L, evenement.cibleId());
    assertEquals("abus", evenement.detail());
    assertEquals(MAINTENANT, evenement.creeLe());
  }

  @Test
  void une_tache_automatique_n_a_ni_utilisateur_ni_adresse() {
    EvenementAudit evenement =
        EvenementAudit.nouveau(Acteur.systeme(), ActionAudit.DOCUMENT_PURGE, 3L, " ", MAINTENANT);

    assertNull(evenement.acteurId());
    assertNull(evenement.adresseIp());
    assertNull(evenement.detail());
  }

  @Test
  void un_detail_trop_long_est_coupe() {
    EvenementAudit evenement =
        EvenementAudit.nouveau(
            Acteur.systeme(), ActionAudit.MISSION_ANNULEE, 1L, "x".repeat(600), MAINTENANT);

    assertEquals(EvenementAudit.LONGUEUR_MAX_DETAIL, evenement.detail().length());
  }

  @Test
  void action_et_date_sont_obligatoires() {
    assertThrows(
        RegleMetierException.class,
        () -> new EvenementAudit(null, 1L, null, 1L, null, null, MAINTENANT));
    assertThrows(
        RegleMetierException.class,
        () -> new EvenementAudit(null, 1L, ActionAudit.ARTISAN_VERIFIE, 1L, null, null, null));
  }

  @Test
  void une_adresse_ip_trop_longue_est_refusee() {
    String ip = "1".repeat(46);
    assertThrows(RegleMetierException.class, () -> new Acteur(1L, ip));
    assertThrows(
        RegleMetierException.class,
        () -> new EvenementAudit(null, 1L, ActionAudit.ARTISAN_VERIFIE, 1L, null, ip, MAINTENANT));
  }

  @Test
  void une_periode_inversee_est_refusee() {
    assertThrows(
        RegleMetierException.class,
        () -> new FiltreAudit(null, null, null, null, MAINTENANT, MAINTENANT.minusSeconds(1)));
    assertNull(FiltreAudit.aucun().action());
    assertEquals(
        MAINTENANT, new FiltreAudit(null, null, null, null, MAINTENANT, MAINTENANT).depuis());
  }

  @Test
  void un_motif_libre_n_est_jamais_journalise_en_clair() {
    Acteur acteur = new Acteur(7L, null);
    Instant date = Instant.parse("2026-12-14T10:00:00Z");

    EvenementAudit avec =
        EvenementAudit.avecMotif(
            acteur, ActionAudit.MISSION_ANNULEE, 1L, "Client injoignable", date);
    EvenementAudit sans =
        EvenementAudit.avecMotif(acteur, ActionAudit.MISSION_ANNULEE, 1L, " ", date);

    assertEquals(EvenementAudit.MOTIF_FOURNI, avec.detail());
    assertNull(sans.detail());
  }
}
