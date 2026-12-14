package fr.bahi27.web.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.domain.catalog.ArtisanSpecialite;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.web.common.FakeProfilArtisanRepository;
import fr.bahi27.web.common.FakeSpecialiteRepository;
import fr.bahi27.web.common.PageReponse;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RechercheArtisanControllerTest {

  private static final String SIRET = "10000000000008";

  private FakeProfilArtisanRepository profilRepository;
  private FakeSpecialiteRepository specialiteRepository;
  private RechercheArtisanController controller;
  private Long plomberieId;

  @BeforeEach
  void preparer() {
    profilRepository = new FakeProfilArtisanRepository();
    specialiteRepository = new FakeSpecialiteRepository();
    controller =
        new RechercheArtisanController(
            new ProfilArtisanService(
                profilRepository, specialiteRepository, numeroSiret -> ResultatAnnuaire.ACTIF));
    plomberieId = specialiteRepository.sauvegarder(new Specialite(1L, "Fuite d'eau", null)).getId();
  }

  @Test
  void retourne_les_artisans_verifies_avec_leurs_specialites() {
    enregistrer(1L, "Marseille", StatutVerification.VERIFIE);

    PageReponse<ArtisanPublicReponse> page = controller.rechercher(plomberieId, "marseille", 0, 20);

    assertEquals(1, page.total());
    ArtisanPublicReponse artisan = page.elements().getFirst();
    assertEquals("Plomberie Durand", artisan.nomAffichage());
    assertEquals("Marseille", artisan.villeIntervention());
    assertEquals("Fuite d'eau", artisan.specialites().getFirst().nom());
    assertEquals(4500L, artisan.specialites().getFirst().tarifHoraireIndicatifCentimes());
    assertEquals(8, artisan.specialites().getFirst().anneesExperience());
  }

  @Test
  void le_dto_public_n_a_aucun_champ_prive() {
    List<String> champs =
        Arrays.stream(ArtisanPublicReponse.class.getRecordComponents())
            .map(composant -> composant.getName())
            .toList();

    assertFalse(champs.contains("numeroSiret"));
    assertFalse(champs.contains("email"));
    assertFalse(champs.contains("telephone"));
    assertFalse(champs.contains("adresse"));
    assertFalse(champs.contains("utilisateurId"));
  }

  @Test
  void ignore_un_artisan_en_attente_de_verification() {
    enregistrer(1L, "Marseille", StatutVerification.EN_ATTENTE);

    assertEquals(0, controller.rechercher(plomberieId, "Marseille", 0, 20).total());
  }

  @Test
  void pagine_les_artisans_trouves() {
    enregistrer(1L, "Marseille", StatutVerification.VERIFIE);
    enregistrer(2L, "Marseille", StatutVerification.VERIFIE);
    enregistrer(3L, "Marseille", StatutVerification.VERIFIE);

    PageReponse<ArtisanPublicReponse> page = controller.rechercher(plomberieId, "Marseille", 1, 2);

    assertEquals(3, page.total());
    assertEquals(1, page.elements().size());
    assertEquals(1, page.page());
  }

  @Test
  void refuse_une_page_trop_grande() {
    assertThrows(
        RegleMetierException.class, () -> controller.rechercher(plomberieId, "Marseille", 0, 51));
  }

  @Test
  void refuse_une_recherche_sans_specialite() {
    assertThrows(RegleMetierException.class, () -> controller.rechercher(null, "Marseille", 0, 20));
  }

  @Test
  void refuse_une_recherche_sans_ville() {
    assertThrows(RegleMetierException.class, () -> controller.rechercher(plomberieId, "  ", 0, 20));
  }

  private void enregistrer(Long utilisateurId, String ville, StatutVerification statut) {
    Instant maintenant = Instant.now();
    ProfilArtisan profil =
        new ProfilArtisan(
            null,
            utilisateurId,
            "Plomberie Durand",
            SIRET,
            ville,
            "Artisan disponible",
            true,
            statut,
            4.5,
            12,
            maintenant,
            maintenant,
            List.of(new ArtisanSpecialite(plomberieId, 4500L, 8)));
    profilRepository.sauvegarder(profil);
  }
}
