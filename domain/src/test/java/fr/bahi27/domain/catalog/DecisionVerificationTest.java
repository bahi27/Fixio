package fr.bahi27.domain.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class DecisionVerificationTest {

  private static final Instant MAINTENANT = Instant.parse("2026-12-13T10:00:00Z");

  private static ProfilArtisan profil() {
    return new ProfilArtisan(1L, "Plomberie Durand", "73282932000074", "Lyon", null);
  }

  @Test
  void un_refus_porte_un_motif_et_une_date() {
    ProfilArtisan profil = profil();

    profil.refuser("  Kbis   illisible, merci de le renvoyer ", MAINTENANT);

    assertEquals(StatutVerification.REFUSE, profil.getStatutVerification());
    assertEquals("Kbis illisible, merci de le renvoyer", profil.getSuivi().motifRefus());
    assertEquals(MAINTENANT, profil.getSuivi().decideLe());
  }

  @Test
  void un_refus_sans_motif_utile_est_impossible() {
    ProfilArtisan profil = profil();

    assertThrows(RegleMetierException.class, () -> profil.refuser(null, MAINTENANT));
    assertThrows(RegleMetierException.class, () -> profil.refuser(" non ", MAINTENANT));
    assertThrows(RegleMetierException.class, () -> profil.refuser("x".repeat(501), MAINTENANT));
    assertEquals(StatutVerification.EN_ATTENTE, profil.getStatutVerification());
  }

  @Test
  void une_verification_est_datee_sans_motif() {
    ProfilArtisan profil = profil();

    profil.verifier(MAINTENANT);

    assertEquals(MAINTENANT, profil.getSuivi().decideLe());
    assertNull(profil.getSuivi().motifRefus());
  }

  @Test
  void un_profil_refuse_peut_demander_un_nouvel_examen() {
    ProfilArtisan profil = profil();
    profil.refuser("Kbis illisible", MAINTENANT);

    profil.demanderReexamen(MAINTENANT.plusSeconds(60));

    assertEquals(StatutVerification.EN_ATTENTE, profil.getStatutVerification());
    assertNull(profil.getSuivi().motifRefus());
    assertNull(profil.getSuivi().decideLe());
    profil.verifier(MAINTENANT.plusSeconds(120));
    assertEquals(StatutVerification.VERIFIE, profil.getStatutVerification());
  }

  @Test
  void seul_un_profil_refuse_demande_un_nouvel_examen() {
    ProfilArtisan enAttente = profil();
    ProfilArtisan verifie = profil();
    verifie.verifier(MAINTENANT);

    assertThrows(RegleMetierException.class, () -> enAttente.demanderReexamen(MAINTENANT));
    assertThrows(RegleMetierException.class, () -> verifie.demanderReexamen(MAINTENANT));
  }
}
