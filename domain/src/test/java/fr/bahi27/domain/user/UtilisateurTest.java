package fr.bahi27.domain.user;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class UtilisateurTest {

  @Test
  void normaliseLEmailEnMinusculesSansEspaces() {
    Utilisateur utilisateur = creerUtilisateur("  Alice.Martin@Exemple.FR ");

    assertEquals("alice.martin@exemple.fr", utilisateur.getEmail());
  }

  @Test
  void refuseUnEmailVide() {
    assertThrows(RegleMetierException.class, () -> creerUtilisateur("   "));
  }

  @Test
  void refuseUnEmailSansArobase() {
    assertThrows(RegleMetierException.class, () -> creerUtilisateur("alice.exemple.fr"));
  }

  @Test
  void changeUnEmailEnLeNormalisant() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");

    utilisateur.changerEmail(" Nouvelle.Adresse@Exemple.FR ");

    assertEquals("nouvelle.adresse@exemple.fr", utilisateur.getEmail());
  }

  @Test
  void refuseUnNouvelEmailInvalide() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");

    assertThrows(RegleMetierException.class, () -> utilisateur.changerEmail("adresse-invalide"));
    assertEquals("alice@exemple.fr", utilisateur.getEmail());
  }

  @Test
  void unCompteActifPeutSeConnecter() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");

    assertEquals(StatutUtilisateur.ACTIF, utilisateur.getStatut());
    assertDoesNotThrow(() -> utilisateur.verifierPeutSeConnecter(Instant.now()));
  }

  @Test
  void unCompteDesactiveNePeutPasSeConnecter() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");

    utilisateur.desactiver();

    assertEquals(StatutUtilisateur.DESACTIVE, utilisateur.getStatut());
    assertThrows(
        RegleMetierException.class, () -> utilisateur.verifierPeutSeConnecter(Instant.now()));
  }

  @Test
  void cinqEchecsVerrouillentLeCompteQuinzeMinutes() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");
    Instant maintenant = Instant.parse("2026-01-01T10:00:00Z");

    for (int essai = 1; essai <= Utilisateur.MAX_ECHECS_CONNEXION; essai++) {
      utilisateur.enregistrerEchecConnexion(maintenant);
    }

    assertEquals(maintenant.plusSeconds(15 * 60), utilisateur.getVerrouilleJusqua());
    assertTrue(utilisateur.estVerrouille(maintenant));
    assertThrows(RegleMetierException.class, () -> utilisateur.verifierPeutSeConnecter(maintenant));
  }

  @Test
  void quatreEchecsNeVerrouillentPasLeCompte() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");
    Instant maintenant = Instant.parse("2026-01-01T10:00:00Z");

    for (int essai = 1; essai < Utilisateur.MAX_ECHECS_CONNEXION; essai++) {
      utilisateur.enregistrerEchecConnexion(maintenant);
    }

    assertFalse(utilisateur.estVerrouille(maintenant));
    assertDoesNotThrow(() -> utilisateur.verifierPeutSeConnecter(maintenant));
  }

  @Test
  void leVerrouillageExpireApresQuinzeMinutes() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");
    Instant maintenant = Instant.parse("2026-01-01T10:00:00Z");
    for (int essai = 1; essai <= Utilisateur.MAX_ECHECS_CONNEXION; essai++) {
      utilisateur.enregistrerEchecConnexion(maintenant);
    }

    Instant apres = maintenant.plusSeconds(15 * 60);

    assertFalse(utilisateur.estVerrouille(apres));
    assertDoesNotThrow(() -> utilisateur.verifierPeutSeConnecter(apres));
  }

  @Test
  void uneConnexionReussieRemetLesCompteursAZero() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");
    Instant maintenant = Instant.parse("2026-01-01T10:00:00Z");
    utilisateur.enregistrerEchecConnexion(maintenant);
    utilisateur.enregistrerEchecConnexion(maintenant);

    utilisateur.reinitialiserEchecsConnexion();

    assertEquals(0, utilisateur.getNbEchecsConnexion());
    assertEquals(null, utilisateur.getVerrouilleJusqua());
  }

  @Test
  void desactiverMetAJourLaDateDeModification() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");

    utilisateur.desactiver();

    assertFalse(utilisateur.getModifieLe().isBefore(utilisateur.getCreeLe()));
  }

  @Test
  void modifieLIdentiteEtNettoieLesEspaces() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");

    utilisateur.modifierIdentite("  Martin ", " Alice ", " 0600000000 ");

    assertEquals("Martin", utilisateur.getNom());
    assertEquals("Alice", utilisateur.getPrenom());
    assertEquals("0600000000", utilisateur.getTelephone());
  }

  @Test
  void accepteUnTelephoneVide() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");

    utilisateur.modifierIdentite("Martin", "Alice", "   ");

    assertEquals(null, utilisateur.getTelephone());
  }

  @Test
  void refuseUnNomOuUnPrenomVide() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");

    assertThrows(
        RegleMetierException.class, () -> utilisateur.modifierIdentite("  ", "Alice", null));
    assertThrows(
        RegleMetierException.class, () -> utilisateur.modifierIdentite("Martin", "", null));
  }

  @Test
  void refuseUnHachageDeMotDePasseVide() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");

    assertThrows(RegleMetierException.class, () -> utilisateur.changerMotDePasse(null));
    assertThrows(RegleMetierException.class, () -> utilisateur.changerMotDePasse("  "));
    assertEquals("hash-de-mot-de-passe", utilisateur.getMotDePasseHash());
  }

  @Test
  void changeLeHachageDuMotDePasse() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");

    utilisateur.changerMotDePasse("nouveau-hash");

    assertEquals("nouveau-hash", utilisateur.getMotDePasseHash());
  }

  private Utilisateur creerUtilisateur(String email) {
    return new Utilisateur(
        email, "hash-de-mot-de-passe", "Martin", "Alice", "0600000000", Role.CLIENT);
  }
}
