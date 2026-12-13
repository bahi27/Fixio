package fr.bahi27.application.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProfilArtisanServiceTest {

  private static final Long UTILISATEUR = 10L;
  private static final Long AUTRE_UTILISATEUR = 20L;
  private static final String SIRET = "10000000000008";
  private static final String AUTRE_SIRET = "10000000000016";
  private static final Long PLOMBERIE_ID = 1L;
  private static final Long ELECTRICITE_ID = 2L;

  private FakeProfilArtisanRepository profilRepository;
  private FakeSpecialiteRepository specialiteRepository;
  private ProfilArtisanService service;

  @BeforeEach
  void preparer() {
    profilRepository = new FakeProfilArtisanRepository();
    specialiteRepository = new FakeSpecialiteRepository();
    specialiteRepository.sauvegarder(new Specialite(1L, "Fuite d'eau", null));
    specialiteRepository.sauvegarder(new Specialite(1L, "Debouchage", null));
    specialiteRepository.sauvegarder(new Specialite(2L, "Tableau electrique", null));
    service =
        new ProfilArtisanService(
            profilRepository, specialiteRepository, numeroSiret -> ResultatAnnuaire.ACTIF);
  }

  @Test
  void cree_un_profil_en_attente_de_verification() {
    ProfilArtisan profil = service.creer(UTILISATEUR, commande(SIRET, "Marseille"));

    assertEquals(StatutVerification.EN_ATTENTE, profil.getStatutVerification());
    assertEquals(UTILISATEUR, profil.getUtilisateurId());
    assertEquals("Plomberie Durand", profil.getNomAffichage());
    assertEquals("marseille", profil.getVilleNormalisee());
    assertEquals(1, profilRepository.tous().size());
  }

  @Test
  void refuse_un_second_profil_pour_le_meme_utilisateur() {
    service.creer(UTILISATEUR, commande(SIRET, "Marseille"));

    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () -> service.creer(UTILISATEUR, commande(AUTRE_SIRET, "Lyon")));

    assertEquals("Cet utilisateur a deja un profil artisan", erreur.getMessage());
  }

  @Test
  void refuse_un_siret_deja_utilise_par_un_autre_artisan() {
    service.creer(UTILISATEUR, commande(SIRET, "Marseille"));

    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () -> service.creer(AUTRE_UTILISATEUR, commande(SIRET, "Lyon")));

    assertEquals("Ce numero SIRET est deja utilise", erreur.getMessage());
  }

  @Test
  void refuse_un_siret_invalide() {
    assertThrows(
        RegleMetierException.class, () -> service.creer(UTILISATEUR, commande("123", "Marseille")));
    assertThrows(
        RegleMetierException.class,
        () -> service.creer(UTILISATEUR, commande("10000000000009", "Marseille")));
    assertEquals(0, profilRepository.tous().size());
  }

  @Test
  void consulte_le_profil_de_l_utilisateur_connecte() {
    service.creer(UTILISATEUR, commande(SIRET, "Marseille"));

    assertEquals(SIRET, service.consulter(UTILISATEUR).getNumeroSiret());
  }

  @Test
  void refuse_de_consulter_un_profil_absent() {
    RessourceIntrouvableException erreur =
        assertThrows(RessourceIntrouvableException.class, () -> service.consulter(UTILISATEUR));

    assertEquals("Profil artisan introuvable", erreur.getMessage());
  }

  @Test
  void modifie_la_ville_la_description_et_la_disponibilite() {
    service.creer(UTILISATEUR, commande(SIRET, "Marseille"));

    ProfilArtisan profil =
        service.modifier(
            UTILISATEUR,
            new ModificationProfilCommand(
                "Plomberie Durand", "Aix-en-Provence", "Plombier", false));

    assertEquals("Aix-en-Provence", profil.getVilleIntervention());
    assertEquals("aix-en-provence", profil.getVilleNormalisee());
    assertEquals("Plombier", profil.getDescription());
    assertFalse(profil.estDisponible());
  }

  @Test
  void modifie_son_nom_d_affichage() {
    service.creer(UTILISATEUR, commande(SIRET, "Marseille"));

    ProfilArtisan profil =
        service.modifier(
            UTILISATEUR,
            new ModificationProfilCommand("  Electricite   Martin ", "Marseille", null, true));

    assertEquals("Electricite Martin", profil.getNomAffichage());
  }

  @Test
  void refuse_un_nom_d_affichage_vide_a_la_modification() {
    service.creer(UTILISATEUR, commande(SIRET, "Marseille"));

    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () ->
                service.modifier(
                    UTILISATEUR, new ModificationProfilCommand("  ", "Marseille", null, true)));

    assertEquals("Le nom d'affichage est obligatoire", erreur.getMessage());
  }

  @Test
  void un_profil_verifie_qui_change_de_siret_repasse_en_attente() {
    ProfilArtisan cree = service.creer(UTILISATEUR, commande(SIRET, "Marseille"));
    service.verifier(cree.getId(), StatutVerification.VERIFIE);

    ProfilArtisan profil = service.changerSiret(UTILISATEUR, AUTRE_SIRET);

    assertEquals(AUTRE_SIRET, profil.getNumeroSiret());
    assertEquals(StatutVerification.EN_ATTENTE, profil.getStatutVerification());
  }

  @Test
  void refuse_de_prendre_le_siret_d_un_autre_artisan() {
    service.creer(AUTRE_UTILISATEUR, commande(AUTRE_SIRET, "Lyon"));
    service.creer(UTILISATEUR, commande(SIRET, "Marseille"));

    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class, () -> service.changerSiret(UTILISATEUR, AUTRE_SIRET));

    assertEquals("Ce numero SIRET est deja utilise", erreur.getMessage());
  }

  @Test
  void ajoute_des_specialites_avec_tarif_et_experience() {
    service.creer(UTILISATEUR, commande(SIRET, "Marseille"));

    ProfilArtisan profil =
        service.definirSpecialites(
            UTILISATEUR,
            List.of(specialite(PLOMBERIE_ID, 4500L, 8), specialite(ELECTRICITE_ID, 5000L, 3)));

    assertEquals(2, profil.getSpecialites().size());
    assertEquals(4500L, profil.getSpecialites().get(0).getTarifHoraireIndicatifCentimes());
    assertEquals(3, profil.getSpecialites().get(1).getAnneesExperience());
  }

  @Test
  void remplace_la_liste_en_modifiant_les_conservees_et_en_retirant_les_absentes() {
    service.creer(UTILISATEUR, commande(SIRET, "Marseille"));
    service.definirSpecialites(
        UTILISATEUR,
        List.of(specialite(PLOMBERIE_ID, 4500L, 8), specialite(ELECTRICITE_ID, 5000L, 3)));

    ProfilArtisan profil =
        service.definirSpecialites(UTILISATEUR, List.of(specialite(PLOMBERIE_ID, 5500L, 9)));

    assertEquals(1, profil.getSpecialites().size());
    assertEquals(PLOMBERIE_ID, profil.getSpecialites().getFirst().getSpecialiteId());
    assertEquals(5500L, profil.getSpecialites().getFirst().getTarifHoraireIndicatifCentimes());
    assertEquals(9, profil.getSpecialites().getFirst().getAnneesExperience());
  }

  @Test
  void refuse_une_specialite_presente_deux_fois() {
    service.creer(UTILISATEUR, commande(SIRET, "Marseille"));

    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () ->
                service.definirSpecialites(
                    UTILISATEUR,
                    List.of(
                        specialite(PLOMBERIE_ID, 4500L, 8), specialite(PLOMBERIE_ID, 4600L, 8))));

    assertEquals("Une specialite est presente deux fois dans la liste", erreur.getMessage());
  }

  @Test
  void refuse_une_specialite_inconnue() {
    service.creer(UTILISATEUR, commande(SIRET, "Marseille"));

    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () -> service.definirSpecialites(UTILISATEUR, List.of(specialite(99L, 4500L, 8))));

    assertEquals("Specialite introuvable", erreur.getMessage());
  }

  @Test
  void refuse_un_tarif_non_positif_ou_une_experience_negative() {
    service.creer(UTILISATEUR, commande(SIRET, "Marseille"));

    assertThrows(
        RegleMetierException.class,
        () -> service.definirSpecialites(UTILISATEUR, List.of(specialite(PLOMBERIE_ID, 0L, 8))));
    assertThrows(
        RegleMetierException.class,
        () ->
            service.definirSpecialites(UTILISATEUR, List.of(specialite(PLOMBERIE_ID, 4500L, -1))));
  }

  @Test
  void un_administrateur_verifie_ou_refuse_un_profil_en_attente() {
    ProfilArtisan cree = service.creer(UTILISATEUR, commande(SIRET, "Marseille"));

    ProfilArtisan verifie = service.verifier(cree.getId(), StatutVerification.VERIFIE);
    assertTrue(verifie.estVerifie());

    ProfilArtisan refuse =
        service.verifier(
            service.creer(AUTRE_UTILISATEUR, commande(AUTRE_SIRET, "Lyon")).getId(),
            StatutVerification.REFUSE);
    assertEquals(StatutVerification.REFUSE, refuse.getStatutVerification());
  }

  @Test
  void refuse_une_cible_de_verification_invalide() {
    ProfilArtisan cree = service.creer(UTILISATEUR, commande(SIRET, "Marseille"));

    assertThrows(
        RegleMetierException.class,
        () -> service.verifier(cree.getId(), StatutVerification.EN_ATTENTE));
    assertThrows(RegleMetierException.class, () -> service.verifier(cree.getId(), null));
  }

  @Test
  void refuse_de_verifier_un_profil_deja_traite() {
    ProfilArtisan cree = service.creer(UTILISATEUR, commande(SIRET, "Marseille"));
    service.verifier(cree.getId(), StatutVerification.VERIFIE);

    assertThrows(
        RegleMetierException.class,
        () -> service.verifier(cree.getId(), StatutVerification.REFUSE));
  }

  @Test
  void refuse_de_verifier_un_profil_inexistant() {
    RessourceIntrouvableException erreur =
        assertThrows(
            RessourceIntrouvableException.class,
            () -> service.verifier(99L, StatutVerification.VERIFIE));

    assertEquals("Profil artisan introuvable", erreur.getMessage());
  }

  private static CreationProfilCommand commande(String siret, String ville) {
    return new CreationProfilCommand("Plomberie Durand", siret, ville, "Artisan disponible");
  }

  private static SpecialiteArtisanCommand specialite(
      Long specialiteId, Long tarifCentimes, int anneesExperience) {
    return new SpecialiteArtisanCommand(specialiteId, tarifCentimes, anneesExperience);
  }
}
