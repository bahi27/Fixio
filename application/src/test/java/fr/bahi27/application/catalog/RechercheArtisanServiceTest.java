package fr.bahi27.application.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.catalog.ArtisanSpecialite;
import fr.bahi27.domain.catalog.CategorieMetier;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RechercheArtisanServiceTest {

  private static final String SIRET = "73282932000074";

  private FakeProfilArtisanRepository profilRepository;
  private FakeSpecialiteRepository specialiteRepository;
  private ProfilArtisanService service;
  private Long plomberieId;

  @BeforeEach
  void preparer() {
    profilRepository = new FakeProfilArtisanRepository();
    specialiteRepository = new FakeSpecialiteRepository();
    service =
        new ProfilArtisanService(
            profilRepository, specialiteRepository, numeroSiret -> ResultatAnnuaire.ACTIF);
    plomberieId = specialiteRepository.sauvegarder(new Specialite(1L, "Fuite d'eau", null)).getId();
    specialiteRepository.sauvegarder(new Specialite(1L, "Debouchage", null));
  }

  @Test
  void trouve_un_artisan_verifie_de_la_ville_avec_sa_specialite() {
    enregistrer(10L, SIRET, "Marseille", StatutVerification.VERIFIE, plomberieId);

    PageResultat<ArtisanTrouve> page =
        service.rechercherArtisans(plomberieId, "Marseille", page(0, 20));

    assertEquals(1, page.total());
    ArtisanTrouve artisan = page.elements().get(0);
    assertEquals("Plomberie Durand", artisan.nomAffichage());
    assertEquals("Marseille", artisan.villeIntervention());
    assertEquals(1, artisan.specialites().size());
    assertEquals("Fuite d'eau", artisan.specialites().get(0).nom());
    assertEquals(4500L, artisan.specialites().get(0).tarifHoraireIndicatifCentimes());
    assertEquals(8, artisan.specialites().get(0).anneesExperience());
  }

  @Test
  void ignore_un_artisan_en_attente_de_verification() {
    enregistrer(10L, SIRET, "Marseille", StatutVerification.EN_ATTENTE, plomberieId);

    PageResultat<ArtisanTrouve> page =
        service.rechercherArtisans(plomberieId, "Marseille", page(0, 20));

    assertEquals(0, page.total());
  }

  @Test
  void ignore_un_artisan_verifie_d_une_autre_ville() {
    enregistrer(10L, SIRET, "Lyon", StatutVerification.VERIFIE, plomberieId);

    PageResultat<ArtisanTrouve> page =
        service.rechercherArtisans(plomberieId, "Marseille", page(0, 20));

    assertEquals(0, page.total());
  }

  @Test
  void la_ville_est_comparee_sans_casse_ni_accents() {
    enregistrer(10L, SIRET, "Saint-Étienne", StatutVerification.VERIFIE, plomberieId);

    PageResultat<ArtisanTrouve> page =
        service.rechercherArtisans(plomberieId, "  SAINT-ETIENNE ", page(0, 20));

    assertEquals(1, page.total());
  }

  @Test
  void une_nouvelle_demande_previent_les_artisans_verifies_du_metier_a_moins_de_100_km() {
    Long memeCategorie =
        specialiteRepository.sauvegarder(new Specialite(1L, "Chauffe-eau", null)).getId();
    Long autreCategorie =
        specialiteRepository.sauvegarder(new Specialite(2L, "Tableau", null)).getId();
    enregistrer(10L, "73282932000074", "Lyon", StatutVerification.VERIFIE, plomberieId);
    enregistrer(11L, "55210055400013", "Lyon", StatutVerification.VERIFIE, memeCategorie);
    enregistrer(12L, "35600000000048", "Lyon", StatutVerification.VERIFIE, autreCategorie);
    enregistrer(13L, "10000000000008", "Lyon", StatutVerification.EN_ATTENTE, plomberieId);
    enregistrer(14L, "10000000000016", "Marseille", StatutVerification.VERIFIE, plomberieId);
    enregistrer(15L, "10000000000024", "Saint-Étienne", StatutVerification.VERIFIE, plomberieId);

    assertEquals(
        Set.of(10L, 11L, 15L), Set.copyOf(service.artisansAPrevenir(plomberieId, "69003")));
  }

  @Test
  void une_demande_autre_previent_tous_les_metiers_mais_pas_un_artisan_sans_metier() {
    Long electricite =
        specialiteRepository.sauvegarder(new Specialite(2L, "Tableau", null)).getId();
    Long autre =
        specialiteRepository
            .sauvegarder(
                Specialite.generaleDe(new CategorieMetier(3L, Specialite.AUTRE, null, null, null)))
            .getId();
    enregistrer(10L, "73282932000074", "Lyon", StatutVerification.VERIFIE, plomberieId);
    enregistrer(11L, "55210055400013", "Villeurbanne", StatutVerification.VERIFIE, electricite);
    enregistrer(12L, "35600000000048", "Lyon", StatutVerification.VERIFIE, null);

    assertEquals(Set.of(10L, 11L), Set.copyOf(service.artisansAPrevenir(autre, "69003")));
  }

  @Test
  void pagine_les_artisans_trouves() {
    enregistrer(10L, "73282932000074", "Marseille", StatutVerification.VERIFIE, plomberieId);
    enregistrer(11L, "55210055400013", "Marseille", StatutVerification.VERIFIE, plomberieId);
    enregistrer(12L, "35600000000048", "Marseille", StatutVerification.VERIFIE, plomberieId);

    PageResultat<ArtisanTrouve> premiere =
        service.rechercherArtisans(plomberieId, "Marseille", page(0, 2));
    PageResultat<ArtisanTrouve> seconde =
        service.rechercherArtisans(plomberieId, "Marseille", page(1, 2));

    assertEquals(3, premiere.total());
    assertEquals(2, premiere.elements().size());
    assertEquals(1, seconde.elements().size());
  }

  @Test
  void refuse_une_recherche_sans_specialite() {
    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () -> service.rechercherArtisans(null, "Marseille", page(0, 20)));

    assertEquals("La specialite recherchee est obligatoire", erreur.getMessage());
  }

  @Test
  void refuse_une_recherche_sans_ville() {
    assertThrows(
        RegleMetierException.class,
        () -> service.rechercherArtisans(plomberieId, "  ", page(0, 20)));
  }

  private void enregistrer(
      Long utilisateurId,
      String siret,
      String ville,
      StatutVerification statut,
      Long specialiteId) {
    Instant maintenant = Instant.now();
    ProfilArtisan profil =
        new ProfilArtisan(
            null,
            utilisateurId,
            "Plomberie Durand",
            siret,
            ville,
            "Artisan disponible",
            true,
            statut,
            4.5,
            12,
            maintenant,
            maintenant,
            specialiteId == null
                ? List.of()
                : List.of(new ArtisanSpecialite(specialiteId, 4500L, 8)));
    profilRepository.sauvegarder(profil);
  }

  private static PageRequete page(int numero, int taille) {
    return new PageRequete(numero, taille);
  }
}
