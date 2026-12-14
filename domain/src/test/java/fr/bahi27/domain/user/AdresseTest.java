package fr.bahi27.domain.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class AdresseTest {

  @Test
  void creeUneAdresseAvecSesChamps() {
    Adresse adresse = new Adresse(1L, " 12 rue des Lilas ", "75011", "Paris", "France", false);

    assertEquals(1L, adresse.getUtilisateurId());
    assertEquals("12 rue des Lilas", adresse.getRue());
    assertEquals("75011", adresse.getCodePostal());
    assertEquals("Paris", adresse.getVille());
    assertEquals("France", adresse.getPays());
    assertFalse(adresse.estParDefaut());
  }

  @Test
  void refuseUneAdresseSansUtilisateur() {
    assertThrows(
        RegleMetierException.class,
        () -> new Adresse(null, "12 rue des Lilas", "75011", "Paris", "France", false));
  }

  @Test
  void refuseUneRueVide() {
    assertThrows(
        RegleMetierException.class, () -> new Adresse(1L, "  ", "75011", "Paris", "France", false));
  }

  @Test
  void refuseUnCodePostalVide() {
    assertThrows(
        RegleMetierException.class,
        () -> new Adresse(1L, "12 rue des Lilas", "", "Paris", "France", false));
  }

  @Test
  void refuseUneVilleVide() {
    assertThrows(
        RegleMetierException.class,
        () -> new Adresse(1L, "12 rue des Lilas", "75011", null, "France", false));
  }

  @Test
  void refuseUnPaysVide() {
    assertThrows(
        RegleMetierException.class,
        () -> new Adresse(1L, "12 rue des Lilas", "75011", "Paris", " ", false));
  }

  @Test
  void peutEtreMarqueePuisRetireeCommeAdresseParDefaut() {
    Adresse adresse = new Adresse(1L, "12 rue des Lilas", "75011", "Paris", "France", false);

    adresse.marquerParDefaut();
    assertTrue(adresse.estParDefaut());

    adresse.retirerParDefaut();
    assertFalse(adresse.estParDefaut());
  }

  @Test
  void uneAdresseCreeeNAPasEncoreDIdentifiant() {
    Adresse adresse = new Adresse(1L, "12 rue des Lilas", "75011", "Paris", "France", false);

    assertNull(adresse.getId());
  }

  @Test
  void reconstitueUneAdresseAvecSonIdentifiantEtSesDates() {
    Instant creeLe = Instant.parse("2026-01-10T08:00:00Z");
    Instant modifieLe = Instant.parse("2026-01-11T09:30:00Z");

    Adresse adresse =
        new Adresse(
            42L, 7L, "12 rue des Lilas", "75011", "Paris", "France", true, creeLe, modifieLe);

    assertEquals(42L, adresse.getId());
    assertEquals(7L, adresse.getUtilisateurId());
    assertTrue(adresse.estParDefaut());
    assertEquals(creeLe, adresse.getCreeLe());
    assertEquals(modifieLe, adresse.getModifieLe());
  }

  @Test
  void supprimerGardeLeContenuEtRetireLeDefaut() {
    Instant suppression = Instant.parse("2026-02-01T10:00:00Z");
    Adresse adresse = new Adresse(1L, "12 rue des Lilas", "75011", "Paris", "France", true);
    assertFalse(adresse.estSupprimee());

    adresse.supprimer(suppression);

    assertTrue(adresse.estSupprimee());
    assertFalse(adresse.estParDefaut());
    assertEquals(suppression, adresse.getSupprimeeLe());
    assertEquals(suppression, adresse.getModifieLe());
    assertEquals("12 rue des Lilas", adresse.getRue());
    assertThrows(RegleMetierException.class, () -> adresse.supprimer(suppression));
  }

  @Test
  void appartientSeulementASonProprietaire() {
    Adresse adresse = new Adresse(1L, "12 rue des Lilas", "75011", "Paris", "France", true);

    assertTrue(adresse.appartientA(1L));
    assertFalse(adresse.appartientA(2L));
  }

  @Test
  void anonymiser_efface_la_rue_et_supprime_l_adresse() {
    Adresse adresse = new Adresse(1L, "12 rue des Lilas", "75011", "Paris", "France", true);
    Instant maintenant = Instant.parse("2026-06-01T10:00:00Z");

    adresse.anonymiser(maintenant);

    assertEquals(Adresse.RUE_SUPPRIMEE, adresse.getRue());
    assertEquals(maintenant, adresse.getSupprimeeLe());
    assertFalse(adresse.estParDefaut());
    adresse.anonymiser(maintenant.plusSeconds(5));
    assertEquals(maintenant, adresse.getSupprimeeLe());
  }
}
