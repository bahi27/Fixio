package fr.bahi27.web.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.web.common.FakeProfilArtisanRepository;
import fr.bahi27.web.common.FakeSpecialiteRepository;
import fr.bahi27.web.common.FakeUtilisateurRepository;
import fr.bahi27.web.common.UtilisateurCourant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ProfilArtisanControllerTest {

  private static final String SIRET = "10000000000008";

  private FakeProfilArtisanRepository profilRepository;
  private FakeSpecialiteRepository specialiteRepository;
  private ProfilArtisanService service;
  private ProfilArtisanController controller;
  private MockHttpServletRequest requete;

  @BeforeEach
  void preparer() {
    profilRepository = new FakeProfilArtisanRepository();
    specialiteRepository = new FakeSpecialiteRepository();
    service =
        new ProfilArtisanService(
            profilRepository, specialiteRepository, numeroSiret -> ResultatAnnuaire.ACTIF);
    controller = new ProfilArtisanController(service);
    Utilisateur artisan =
        new FakeUtilisateurRepository()
            .sauvegarder(
                new Utilisateur(
                    "artisan@exemple.fr", "hache", "Dupont", "Jean", null, Role.ARTISAN));
    requete = new MockHttpServletRequest();
    requete.setAttribute(UtilisateurCourant.ATTRIBUT_UTILISATEUR, artisan);
  }

  @Test
  void cree_et_consulte_son_profil() {
    ProfilArtisanReponse creee = controller.creer(requete, creation(SIRET, "Marseille"));

    assertEquals(StatutVerification.EN_ATTENTE, creee.statutVerification());
    assertEquals("Plomberie Durand", creee.nomAffichage());
    assertEquals(SIRET, controller.consulter(requete).numeroSiret());
  }

  @Test
  void refuse_un_second_profil() {
    controller.creer(requete, creation(SIRET, "Marseille"));

    assertThrows(
        RegleMetierException.class, () -> controller.creer(requete, creation(SIRET, "Lyon")));
  }

  @Test
  void modifie_son_profil() {
    controller.creer(requete, creation(SIRET, "Marseille"));

    ProfilArtisanReponse modifiee =
        controller.modifier(
            requete,
            new ModificationProfilArtisanRequete("Plomberie Durand", "Lyon", "Plombier", false));

    assertEquals("Lyon", modifiee.villeIntervention());
    assertEquals("Plombier", modifiee.description());
    assertFalse(modifiee.disponible());
  }

  @Test
  void un_profil_verifie_repasse_en_attente_apres_un_changement_de_siret() {
    ProfilArtisanReponse creee = controller.creer(requete, creation(SIRET, "Marseille"));
    service.verifier(creee.id(), StatutVerification.VERIFIE);

    ProfilArtisanReponse modifiee =
        controller.changerSiret(requete, new ChangementSiretRequete("10000000000016"));

    assertEquals("10000000000016", modifiee.numeroSiret());
    assertEquals(StatutVerification.EN_ATTENTE, modifiee.statutVerification());
  }

  @Test
  void gere_ses_specialites_avec_tarif_et_experience() {
    controller.creer(requete, creation(SIRET, "Marseille"));
    Long specialiteId = specialiteRepository.sauvegarder(new Specialite(1L, "Fuite", null)).getId();

    ProfilArtisanReponse reponse =
        controller.definirSpecialites(requete, specialites(specialiteId, 4500L));

    assertEquals(1, reponse.specialites().size());
    assertEquals(4500L, reponse.specialites().getFirst().tarifHoraireIndicatifCentimes());
    assertEquals(8, reponse.specialites().getFirst().anneesExperience());
  }

  @Test
  void refuse_une_specialite_inexistante() {
    controller.creer(requete, creation(SIRET, "Marseille"));

    assertThrows(
        RegleMetierException.class,
        () -> controller.definirSpecialites(requete, specialites(99L, 4500L)));
  }

  @Test
  void une_liste_vide_retire_toutes_les_specialites() {
    controller.creer(requete, creation(SIRET, "Marseille"));
    Long specialiteId = specialiteRepository.sauvegarder(new Specialite(1L, "Fuite", null)).getId();
    controller.definirSpecialites(requete, specialites(specialiteId, 4500L));

    ProfilArtisanReponse reponse =
        controller.definirSpecialites(requete, new SpecialitesArtisanRequete(List.of()));

    assertEquals(0, reponse.specialites().size());
  }

  private static SpecialitesArtisanRequete specialites(Long specialiteId, Long tarif) {
    return new SpecialitesArtisanRequete(
        List.of(new SpecialitesArtisanRequete.SpecialiteRequete(specialiteId, tarif, 8)));
  }

  private static CreationProfilArtisanRequete creation(String siret, String ville) {
    return new CreationProfilArtisanRequete("Plomberie Durand", siret, ville, "Artisan disponible");
  }
}
