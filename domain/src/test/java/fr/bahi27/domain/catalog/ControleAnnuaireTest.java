package fr.bahi27.domain.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ControleAnnuaireTest {

  private static ProfilArtisan nouveauProfil() {
    return new ProfilArtisan(1L, "Plomberie Durand", "73282932000074", "Lyon", null);
  }

  @Test
  void un_nouveau_profil_n_est_pas_encore_controle() {
    SuiviVerification suivi = nouveauProfil().getSuivi();

    assertEquals(ResultatAnnuaire.NON_CONTROLE, suivi.annuaire());
    assertNull(suivi.motifRefus());
    assertNull(suivi.decideLe());
  }

  @Test
  void garde_le_resultat_de_l_annuaire() {
    ProfilArtisan profil = nouveauProfil();

    profil.noterResultatAnnuaire(ResultatAnnuaire.ACTIF);
    assertEquals(ResultatAnnuaire.ACTIF, profil.getSuivi().annuaire());
    profil.noterResultatAnnuaire(ResultatAnnuaire.INTROUVABLE);
    assertEquals(ResultatAnnuaire.INTROUVABLE, profil.getSuivi().annuaire());
    profil.noterResultatAnnuaire(null);
    assertEquals(ResultatAnnuaire.NON_CONTROLE, profil.getSuivi().annuaire());
  }

  @Test
  void un_etablissement_ferme_est_refuse() {
    ProfilArtisan profil = nouveauProfil();

    assertThrows(
        RegleMetierException.class, () -> profil.noterResultatAnnuaire(ResultatAnnuaire.FERME));
    assertEquals(ResultatAnnuaire.NON_CONTROLE, profil.getSuivi().annuaire());
  }

  @Test
  void reconstitue_le_suivi_enregistre() {
    Instant decision = Instant.parse("2026-12-01T10:00:00Z");
    ProfilArtisan profil =
        new ProfilArtisan(
            5L,
            1L,
            "Plomberie Durand",
            "73282932000074",
            "Lyon",
            null,
            true,
            StatutVerification.REFUSE,
            0,
            0,
            decision,
            decision,
            List.of(),
            new SuiviVerification(ResultatAnnuaire.ACTIF, "Kbis illisible", decision));

    assertEquals("Kbis illisible", profil.getSuivi().motifRefus());
    assertEquals(decision, profil.getSuivi().decideLe());
    assertEquals(ResultatAnnuaire.NON_CONTROLE, new SuiviVerification(null, null, null).annuaire());
  }
}
