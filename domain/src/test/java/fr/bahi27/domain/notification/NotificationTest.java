package fr.bahi27.domain.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class NotificationTest {

  private static final Instant MAINTENANT = Instant.parse("2026-12-14T10:00:00Z");

  @Test
  void la_premiere_lecture_compte() {
    Notification notification =
        Notification.nouvelle(1L, TypeNotification.NOUVEAU_MESSAGE, 5L, MAINTENANT);
    assertFalse(notification.estLue());
    notification.marquerLue(MAINTENANT.plusSeconds(10));
    notification.marquerLue(MAINTENANT.plusSeconds(20));
    assertTrue(notification.estLue());
    assertEquals(MAINTENANT.plusSeconds(10), notification.getLueLe());
  }

  @Test
  void une_notification_exige_destinataire_type_et_cible() {
    assertThrows(
        RegleMetierException.class,
        () -> Notification.nouvelle(null, TypeNotification.NOUVEL_AVIS, 1L, MAINTENANT));
    assertThrows(RegleMetierException.class, () -> Notification.nouvelle(1L, null, 1L, MAINTENANT));
    assertThrows(
        RegleMetierException.class,
        () -> Notification.nouvelle(1L, TypeNotification.NOUVEL_AVIS, null, MAINTENANT));
  }

  @Test
  void chaque_type_a_sa_categorie() {
    assertEquals(CategorieNotification.OFFRES, TypeNotification.NOUVELLE_OFFRE.categorie());
    assertEquals(CategorieNotification.OFFRES, TypeNotification.OFFRE_ACCEPTEE.categorie());
    assertEquals(CategorieNotification.MESSAGES, TypeNotification.NOUVEAU_MESSAGE.categorie());
    assertEquals(CategorieNotification.MISSIONS, TypeNotification.MISSION_ANNULEE.categorie());
    assertEquals(CategorieNotification.MISSIONS, TypeNotification.NOUVEL_AVIS.categorie());
  }

  @Test
  void sans_choix_tous_les_emails_sont_actives_puis_chacun_se_coupe() {
    PreferencesNotification preferences = PreferencesNotification.parDefaut(1L);
    for (CategorieNotification categorie : CategorieNotification.values()) {
      assertTrue(preferences.accepteCourriel(categorie));
    }
    preferences.choisir(true, false, true, MAINTENANT);
    assertTrue(preferences.accepteCourriel(CategorieNotification.OFFRES));
    assertFalse(preferences.accepteCourriel(CategorieNotification.MESSAGES));
    assertTrue(preferences.accepteCourriel(CategorieNotification.MISSIONS));
    assertEquals(MAINTENANT, preferences.getModifieLe());
  }
}
