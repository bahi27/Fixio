package fr.bahi27.domain.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.DetecteurCoordonnees;
import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class MessageMissionTest {

  private static final Instant MAINTENANT = Instant.parse("2026-12-14T10:00:00Z");
  private static final Long AUTEUR = 1L;
  private static final Long AUTRE = 2L;

  @Test
  void un_message_est_un_texte_non_vide_de_mille_caracteres_au_plus() {
    assertThrows(RegleMetierException.class, () -> ecrire("   "));
    assertThrows(RegleMetierException.class, () -> ecrire(null));
    assertThrows(RegleMetierException.class, () -> ecrire("a".repeat(1001)));
    assertEquals("Bonjour", ecrire("  Bonjour ").getContenu());
    assertEquals(1000, ecrire("a".repeat(1000)).getContenu().length());
  }

  @Test
  void un_message_avec_un_telephone_ou_un_email_est_refuse() {
    for (String texte :
        new String[] {
          "Appelez le 06 12 34 56 78",
          "mon numero : 0612345678",
          "+33 6.12.34.56.78",
          "ecrivez a camille@exemple.fr",
          "(06)-12-34-56-78"
        }) {
      RegleMetierException refus = assertThrows(RegleMetierException.class, () -> ecrire(texte));
      assertEquals(MessageMission.SANS_COORDONNEES, refus.getMessage());
    }
  }

  @Test
  void un_message_ordinaire_avec_des_nombres_passe() {
    for (String texte :
        new String[] {
          "Je passe le 20/12/2026 vers 9 h 30",
          "Prix 1 500 euros, 3 robinets",
          "Code 4521 au portail",
          "Rendez-vous @ 9h"
        }) {
      assertFalse(DetecteurCoordonnees.contientCoordonnees(texte), texte);
    }
  }

  @Test
  void on_ne_signale_que_le_message_de_l_autre_et_une_seule_fois() {
    MessageMission message = ecrire("Bonjour");
    assertThrows(RegleMetierException.class, () -> message.signaler(AUTEUR, MAINTENANT));
    message.signaler(AUTRE, MAINTENANT);
    message.signaler(AUTRE, MAINTENANT.plusSeconds(5));
    assertEquals(MAINTENANT, message.getSignaleLe());
    assertTrue(message.estEnAttenteDeModeration());
  }

  @Test
  void un_signalement_classe_ne_revient_pas() {
    MessageMission message = ecrire("Bonjour");
    assertThrows(RegleMetierException.class, () -> message.classer(MAINTENANT));
    message.signaler(AUTRE, MAINTENANT);
    message.classer(MAINTENANT.plusSeconds(1));
    assertFalse(message.estEnAttenteDeModeration());
    message.signaler(AUTRE, MAINTENANT.plusSeconds(2));
    assertFalse(message.estEnAttenteDeModeration());
    assertThrows(RegleMetierException.class, () -> message.classer(MAINTENANT));
  }

  @Test
  void un_message_masque_sort_de_la_moderation() {
    MessageMission message = ecrire("Bonjour");
    message.signaler(AUTRE, MAINTENANT);
    message.masquer(MAINTENANT.plusSeconds(1));
    message.masquer(MAINTENANT.plusSeconds(2));
    assertTrue(message.estMasque());
    assertEquals(MAINTENANT.plusSeconds(1), message.getMasqueLe());
    assertFalse(message.estEnAttenteDeModeration());
    assertNull(message.getClasseLe());
  }

  @Test
  void la_suppression_du_compte_efface_le_texte() {
    MessageMission message = ecrire("Je suis au 3e etage");
    message.effacerContenu();
    assertEquals(MessageMission.CONTENU_SUPPRIME, message.getContenu());
  }

  @Test
  void un_message_exige_sa_mission_et_son_auteur() {
    assertThrows(
        RegleMetierException.class, () -> MessageMission.ecrire(null, AUTEUR, "a", MAINTENANT));
    assertThrows(
        RegleMetierException.class, () -> MessageMission.ecrire(1L, null, "a", MAINTENANT));
  }

  @Test
  void seul_l_auteur_supprime_son_message_et_son_texte_disparait() {
    MessageMission message = ecrire("Bonjour");

    assertThrows(RegleMetierException.class, () -> message.supprimer(AUTRE, MAINTENANT));
    message.supprimer(AUTEUR, MAINTENANT);

    assertTrue(message.estSupprime());
    assertEquals(MessageMission.CONTENU_SUPPRIME, message.getContenu());
  }

  @Test
  void un_message_signale_garde_son_texte_jusqu_a_la_decision_de_l_administrateur() {
    MessageMission message = ecrire("Grossier");
    message.signaler(AUTRE, MAINTENANT);
    message.supprimer(AUTEUR, MAINTENANT);

    assertEquals("Grossier", message.getContenu());
    message.masquer(MAINTENANT);
    assertEquals(MessageMission.CONTENU_SUPPRIME, message.getContenu());
  }

  private static MessageMission ecrire(String texte) {
    return MessageMission.ecrire(10L, AUTEUR, texte, MAINTENANT);
  }
}
