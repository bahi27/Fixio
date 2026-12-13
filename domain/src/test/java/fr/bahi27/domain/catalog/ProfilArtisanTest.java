package fr.bahi27.domain.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProfilArtisanTest {

  private static final String SIRET_VALIDE = "73282932000074";
  private static final String AUTRE_SIRET_VALIDE = "35600000000048";
  private static final String NOM_AFFICHAGE = "Plomberie Durand";

  @Test
  void refuseUnProfilSansUtilisateur() {
    assertThrows(
        RegleMetierException.class,
        () -> new ProfilArtisan(null, NOM_AFFICHAGE, SIRET_VALIDE, "Lyon", "Plombier"));
  }

  @Test
  void refuseUnSiretNul() {
    assertThrows(
        RegleMetierException.class,
        () -> new ProfilArtisan(1L, NOM_AFFICHAGE, null, "Lyon", "Plombier"));
  }

  @Test
  void refuseUnSiretTropCourt() {
    assertThrows(
        RegleMetierException.class,
        () -> new ProfilArtisan(1L, NOM_AFFICHAGE, "7328293200007", "Lyon", "Plombier"));
  }

  @Test
  void refuseUnSiretAvecDesLettres() {
    assertThrows(
        RegleMetierException.class,
        () -> new ProfilArtisan(1L, NOM_AFFICHAGE, "7328293200007A", "Lyon", "Plombier"));
  }

  @Test
  void refuseUnSiretDontLaCleLuhnEstInvalide() {
    assertThrows(
        RegleMetierException.class,
        () -> new ProfilArtisan(1L, NOM_AFFICHAGE, "73282932000075", "Lyon", "Plombier"));
  }

  @Test
  void accepteUnSiretValideEtLeNettoie() {
    ProfilArtisan profil =
        new ProfilArtisan(1L, NOM_AFFICHAGE, " " + SIRET_VALIDE + " ", " Lyon ", " Plombier ");

    assertEquals(SIRET_VALIDE, profil.getNumeroSiret());
    assertEquals("Plombier", profil.getDescription());
  }

  @Test
  void unNouveauProfilEstEnAttenteDisponibleEtSansAvis() {
    ProfilArtisan profil = creerProfil();

    assertEquals(StatutVerification.EN_ATTENTE, profil.getStatutVerification());
    assertTrue(profil.estDisponible());
    assertEquals(0.0, profil.getNoteMoyenne());
    assertEquals(0, profil.getNombreAvis());
    assertFalse(profil.estVerifie());
    assertTrue(profil.getSpecialites().isEmpty());
  }

  @Test
  void unProfilEnAttentePeutEtreVerifie() {
    ProfilArtisan profil = creerProfil();

    profil.verifier();

    assertEquals(StatutVerification.VERIFIE, profil.getStatutVerification());
    assertTrue(profil.estVerifie());
  }

  @Test
  void unProfilEnAttentePeutEtreRefuse() {
    ProfilArtisan profil = creerProfil();

    profil.refuser("Kbis illisible", Instant.now());

    assertEquals(StatutVerification.REFUSE, profil.getStatutVerification());
    assertFalse(profil.estVerifie());
  }

  @Test
  void unProfilDejaVerifieNePeutPasEtreVerifieDeuxFois() {
    ProfilArtisan profil = creerProfil();
    profil.verifier();

    assertThrows(RegleMetierException.class, profil::verifier);
  }

  @Test
  void unProfilRefuseNePeutPlusChangerDeStatut() {
    ProfilArtisan profil = creerProfil();
    profil.refuser("Kbis illisible", Instant.now());

    assertThrows(RegleMetierException.class, profil::verifier);
    assertThrows(RegleMetierException.class, () -> profil.refuser("Kbis illisible", Instant.now()));
  }

  @Test
  void unProfilVerifieQuiChangeDeSiretRepasseEnAttente() {
    ProfilArtisan profil = creerProfil();
    profil.verifier();

    profil.changerSiret(AUTRE_SIRET_VALIDE);

    assertEquals(AUTRE_SIRET_VALIDE, profil.getNumeroSiret());
    assertEquals(StatutVerification.EN_ATTENTE, profil.getStatutVerification());
  }

  @Test
  void unProfilEnAttenteQuiChangeDeSiretResteEnAttente() {
    ProfilArtisan profil = creerProfil();

    profil.changerSiret(AUTRE_SIRET_VALIDE);

    assertEquals(StatutVerification.EN_ATTENTE, profil.getStatutVerification());
  }

  @Test
  void unProfilRefuseQuiChangeDeSiretResteRefuse() {
    ProfilArtisan profil = creerProfil();
    profil.refuser("Kbis illisible", Instant.now());

    profil.changerSiret(AUTRE_SIRET_VALIDE);

    assertEquals(StatutVerification.REFUSE, profil.getStatutVerification());
  }

  @Test
  void refuseUnNouveauSiretInvalide() {
    ProfilArtisan profil = creerProfil();

    assertThrows(RegleMetierException.class, () -> profil.changerSiret("123"));
    assertEquals(SIRET_VALIDE, profil.getNumeroSiret());
  }

  @Test
  void modifieLaDescriptionEtLaDisponibilite() {
    ProfilArtisan profil = creerProfil();

    profil.modifierDescription("  Plombier chauffagiste  ");
    profil.definirDisponibilite(false);

    assertEquals("Plombier chauffagiste", profil.getDescription());
    assertFalse(profil.estDisponible());
  }

  @Test
  void uneDescriptionVideDevientNulle() {
    ProfilArtisan profil = creerProfil();

    profil.modifierDescription("   ");

    assertNull(profil.getDescription());
  }

  @Test
  void ajouteEtModifieUneSpecialite() {
    ProfilArtisan profil = creerProfil();

    profil.ajouterSpecialite(1L, 4500L, 5);
    profil.modifierSpecialite(1L, 5200L, 6);

    assertEquals(1, profil.getSpecialites().size());
    assertEquals(5200L, profil.getSpecialites().get(0).getTarifHoraireIndicatifCentimes());
    assertEquals(6, profil.getSpecialites().get(0).getAnneesExperience());
  }

  @Test
  void refuseUneSpecialiteEnDouble() {
    ProfilArtisan profil = creerProfil();
    profil.ajouterSpecialite(1L, 4500L, 5);

    assertThrows(RegleMetierException.class, () -> profil.ajouterSpecialite(1L, 5000L, 2));
    assertEquals(1, profil.getSpecialites().size());
  }

  @Test
  void refuseDeModifierUneSpecialiteAbsente() {
    ProfilArtisan profil = creerProfil();

    assertThrows(RegleMetierException.class, () -> profil.modifierSpecialite(2L, 4500L, 5));
  }

  @Test
  void retireUneSpecialite() {
    ProfilArtisan profil = creerProfil();
    profil.ajouterSpecialite(1L, 4500L, 5);

    profil.retirerSpecialite(1L);

    assertTrue(profil.getSpecialites().isEmpty());
  }

  @Test
  void refuseDeRetirerUneSpecialiteAbsente() {
    ProfilArtisan profil = creerProfil();

    assertThrows(RegleMetierException.class, () -> profil.retirerSpecialite(2L));
  }

  @Test
  void refuseUneNoteMoyenneHorsBornes() {
    assertThrows(RegleMetierException.class, () -> reconstituer(-0.1, 0));
    assertThrows(RegleMetierException.class, () -> reconstituer(5.1, 0));
  }

  @Test
  void refuseUnNombreDAvisNegatif() {
    assertThrows(RegleMetierException.class, () -> reconstituer(4.0, -1));
  }

  @Test
  void refuseUnStatutDeVerificationNul() {
    assertThrows(
        RegleMetierException.class,
        () ->
            new ProfilArtisan(
                1L,
                1L,
                NOM_AFFICHAGE,
                SIRET_VALIDE,
                "Lyon",
                null,
                true,
                null,
                0.0,
                0,
                Instant.now(),
                Instant.now(),
                List.of()));
  }

  @Test
  void reconstruitUnProfilAvecSesSpecialites() {
    Instant creeLe = Instant.parse("2026-11-24T10:00:00Z");
    Instant modifieLe = Instant.parse("2026-11-24T11:00:00Z");
    ArtisanSpecialite specialite = new ArtisanSpecialite(4L, 2L, 6000L, 12, creeLe, modifieLe);

    ProfilArtisan profil =
        new ProfilArtisan(
            5L,
            1L,
            NOM_AFFICHAGE,
            SIRET_VALIDE,
            "Lyon",
            "Plombier",
            false,
            StatutVerification.VERIFIE,
            4.5,
            12,
            creeLe,
            modifieLe,
            List.of(specialite));

    assertEquals(5L, profil.getId());
    assertEquals(1L, profil.getUtilisateurId());
    assertFalse(profil.estDisponible());
    assertEquals(4.5, profil.getNoteMoyenne());
    assertEquals(12, profil.getNombreAvis());
    assertEquals(1, profil.getSpecialites().size());
    assertEquals(creeLe, profil.getCreeLe());
    assertEquals(modifieLe, profil.getModifieLe());
  }

  @Test
  void laListeDesSpecialitesNePeutPasEtreModifieeDeLExterieur() {
    ProfilArtisan profil = creerProfil();
    profil.ajouterSpecialite(1L, 4500L, 5);

    assertThrows(
        UnsupportedOperationException.class,
        () -> profil.getSpecialites().add(new ArtisanSpecialite(2L, 4500L, 5)));
  }

  private static ProfilArtisan creerProfil() {
    return new ProfilArtisan(1L, NOM_AFFICHAGE, SIRET_VALIDE, "Lyon", "Plombier");
  }

  private static ProfilArtisan reconstituer(double noteMoyenne, int nombreAvis) {
    return new ProfilArtisan(
        1L,
        1L,
        NOM_AFFICHAGE,
        SIRET_VALIDE,
        "Lyon",
        null,
        true,
        StatutVerification.EN_ATTENTE,
        noteMoyenne,
        nombreAvis,
        Instant.now(),
        Instant.now(),
        List.of());
  }
}
