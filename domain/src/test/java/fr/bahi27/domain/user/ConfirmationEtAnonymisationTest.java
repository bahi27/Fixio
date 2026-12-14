package fr.bahi27.domain.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.MessageCourriel;
import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ConfirmationEtAnonymisationTest {

  private static final Instant MAINTENANT = Instant.parse("2026-12-14T10:00:00Z");

  @Test
  void confirmer_garde_la_premiere_date_et_un_nouvel_email_n_est_plus_confirme() {
    Utilisateur utilisateur = utilisateur();
    utilisateur.confirmerEmail(MAINTENANT);
    utilisateur.confirmerEmail(MAINTENANT.plusSeconds(5));

    assertEquals(MAINTENANT, utilisateur.getEmailConfirmeLe());
    utilisateur.changerEmail("JEAN@exemple.fr");
    assertTrue(utilisateur.estEmailConfirme());
    utilisateur.changerEmail("autre@exemple.fr");
    assertFalse(utilisateur.estEmailConfirme());
  }

  @Test
  void anonymiser_efface_l_identite_et_desactive_le_compte() {
    Utilisateur utilisateur = utilisateur();
    utilisateur.confirmerEmail(MAINTENANT);

    utilisateur.anonymiser("!inutilisable", MAINTENANT);

    assertEquals("compte-supprime-7@supprime.invalid", utilisateur.getEmail());
    assertEquals("!inutilisable", utilisateur.getMotDePasseHash());
    assertEquals("Compte", utilisateur.getNom());
    assertNull(utilisateur.getTelephone());
    assertNull(utilisateur.getEmailConfirmeLe());
    assertEquals(StatutUtilisateur.DESACTIVE, utilisateur.getStatut());
  }

  @Test
  void un_courriel_exige_un_destinataire_un_sujet_et_un_corps() {
    assertThrows(RegleMetierException.class, () -> new MessageCourriel("sans-arobase", "s", "c"));
    assertThrows(RegleMetierException.class, () -> new MessageCourriel(null, "s", "c"));
    assertThrows(RegleMetierException.class, () -> new MessageCourriel("a@b.fr", " ", "c"));
    assertThrows(RegleMetierException.class, () -> new MessageCourriel("a@b.fr", "s", null));
    assertEquals("a@b.fr", new MessageCourriel("a@b.fr", "s", "c").destinataire());
  }

  private static Utilisateur utilisateur() {
    return new Utilisateur(
        7L,
        "jean@exemple.fr",
        "hache",
        "Dupont",
        "Jean",
        "0600000000",
        Role.CLIENT,
        StatutUtilisateur.ACTIF,
        MAINTENANT,
        MAINTENANT);
  }
}
