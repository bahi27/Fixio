package fr.bahi27.domain.user;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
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
    assertDoesNotThrow(utilisateur::verifierPeutSeConnecter);
  }

  @Test
  void unCompteDesactiveNePeutPasSeConnecter() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");

    utilisateur.desactiver();

    assertEquals(StatutUtilisateur.DESACTIVE, utilisateur.getStatut());
    assertThrows(RegleMetierException.class, utilisateur::verifierPeutSeConnecter);
  }

  @Test
  void desactiverMetAJourLaDateDeModification() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");

    utilisateur.desactiver();

    assertFalse(utilisateur.getModifieLe().isBefore(utilisateur.getCreeLe()));
  }

  @Test
  void uneNouvelleAdresseParDefautRemplaceLaPrecedente() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");
    Adresse premiere = adresse(1L, true);
    Adresse seconde = adresse(2L, true);

    utilisateur.ajouterAdresse(premiere);
    utilisateur.ajouterAdresse(seconde);

    assertFalse(premiere.estParDefaut());
    assertTrue(seconde.estParDefaut());
  }

  @Test
  void uneAdresseSansDefautNeRetirePasLeDefautExistant() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");
    Adresse parDefaut = adresse(1L, true);
    Adresse secondaire = adresse(2L, false);

    utilisateur.ajouterAdresse(parDefaut);
    utilisateur.ajouterAdresse(secondaire);

    assertTrue(parDefaut.estParDefaut());
    assertFalse(secondaire.estParDefaut());
  }

  @Test
  void changeLAdresseParDefaut() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");
    Adresse premiere = adresse(1L, true);
    Adresse seconde = adresse(2L, false);
    utilisateur.ajouterAdresse(premiere);
    utilisateur.ajouterAdresse(seconde);

    utilisateur.definirAdresseParDefaut(seconde);

    assertFalse(premiere.estParDefaut());
    assertTrue(seconde.estParDefaut());
  }

  @Test
  void refuseUneAdresseQuiNAppartientPasALUtilisateur() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");
    utilisateur.ajouterAdresse(adresse(1L, false));

    assertThrows(
        RegleMetierException.class, () -> utilisateur.definirAdresseParDefaut(adresse(2L, false)));
  }

  @Test
  void laListeDesAdressesNEstPasModifiableDeLExterieur() {
    Utilisateur utilisateur = creerUtilisateur("alice@exemple.fr");
    utilisateur.ajouterAdresse(adresse(1L, false));

    assertThrows(UnsupportedOperationException.class, () -> utilisateur.getAdresses().clear());
  }

  private Utilisateur creerUtilisateur(String email) {
    return new Utilisateur(
        email, "hash-de-mot-de-passe", "Martin", "Alice", "0600000000", Role.CLIENT);
  }

  private Adresse adresse(Long numero, boolean parDefaut) {
    return new Adresse(1L, "12 rue des Lilas " + numero, "75011", "Paris", "France", parDefaut);
  }
}
