package fr.bahi27.application.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.catalog.FakeProfilArtisanRepository;
import fr.bahi27.application.user.FakeUtilisateurRepository;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.notification.TypeNotification;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class NotificationServiceTest {

  private final FakeUtilisateurRepository utilisateurs = new FakeUtilisateurRepository();
  private final FakeProfilArtisanRepository profils = new FakeProfilArtisanRepository();
  private final FauxCourriel courriel = new FauxCourriel();
  private final NotificationService service =
      NotificationsDeTest.avec(utilisateurs, profils, courriel);

  @Test
  void le_client_confirme_est_prevenu_d_une_nouvelle_offre_sans_coordonnees() {
    Utilisateur client = utilisateur("client@exemple.fr", Role.CLIENT, true);

    service.nouvelleOffre(client.getId(), 42L, 1L);

    assertEquals("client@exemple.fr", courriel.dernier().destinataire());
    assertEquals(
        TextesNotification.sujet(TypeNotification.NOUVELLE_OFFRE), courriel.dernier().sujet());
    assertTrue(courriel.dernier().corps().contains("https://site.test/demandes/42"));
    assertFalse(courriel.dernier().corps().contains("0600000000"));
  }

  @Test
  void l_artisan_confirme_est_prevenu_de_l_acceptation() {
    Utilisateur artisan = utilisateur("artisan@exemple.fr", Role.ARTISAN, true);
    ProfilArtisan profil =
        profils.sauvegarder(
            new ProfilArtisan(artisan.getId(), "Plomberie", "73282932000074", "Lyon", null));

    service.offreAcceptee(profil.getId(), 7L);

    assertEquals("artisan@exemple.fr", courriel.dernier().destinataire());
    assertTrue(courriel.dernier().corps().contains("https://site.test/artisan/missions/7"));
  }

  @Test
  void adresse_non_confirmee_compte_suspendu_ou_inconnu_ne_recoivent_rien() {
    Utilisateur nonConfirme = utilisateur("a@exemple.fr", Role.CLIENT, false);
    Utilisateur suspendu = utilisateur("b@exemple.fr", Role.CLIENT, true);
    suspendu.suspendre(Instant.now());
    utilisateurs.sauvegarder(suspendu);

    service.nouvelleOffre(nonConfirme.getId(), 1L, 1L);
    service.nouvelleOffre(suspendu.getId(), 1L, 1L);
    service.nouvelleOffre(999L, 1L, 1L);
    service.offreAcceptee(999L, 1L);

    assertTrue(courriel.envoyes().isEmpty());
  }

  @Test
  void les_liens_exigent_une_base_et_retirent_la_barre_finale() {
    assertEquals(
        "https://a.test/reinitialisation#jeton=x",
        new LiensApplication(" https://a.test// ").reinitialisation("x"));
    assertThrows(RegleMetierException.class, () -> new LiensApplication(" "));
    assertThrows(RegleMetierException.class, () -> new LiensApplication(null));
  }

  private Utilisateur utilisateur(String email, Role role, boolean confirme) {
    Utilisateur utilisateur = new Utilisateur(email, "hash", "Nom", "Prenom", "0600000000", role);
    if (confirme) {
      utilisateur.confirmerEmail(Instant.now());
    }
    return utilisateurs.sauvegarder(utilisateur);
  }
}
