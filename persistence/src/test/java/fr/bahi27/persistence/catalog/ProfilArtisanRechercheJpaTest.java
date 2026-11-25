package fr.bahi27.persistence.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.domain.catalog.CategorieMetier;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.persistence.PersistenceTestConfiguration;
import fr.bahi27.persistence.user.UtilisateurRepositoryJpa;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(classes = PersistenceTestConfiguration.class)
@Testcontainers
class ProfilArtisanRechercheJpaTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private ProfilArtisanRepositoryJpa repository;

  @Autowired private CategorieMetierRepositoryJpa categorieRepository;

  @Autowired private SpecialiteRepositoryJpa specialiteRepository;

  @Autowired private UtilisateurRepositoryJpa utilisateurRepository;

  @Autowired private JdbcTemplate jdbcTemplate;

  private Long plomberieId;
  private Long fuiteId;
  private Long chauffageId;

  @BeforeEach
  void preparerLeCatalogue() {
    jdbcTemplate.update("DELETE FROM artisan_specialite");
    jdbcTemplate.update("DELETE FROM profil_artisan");
    jdbcTemplate.update("DELETE FROM specialite");
    jdbcTemplate.update("DELETE FROM categorie_metier");
    plomberieId = categorieRepository.sauvegarder(uneCategorie()).getId();
    fuiteId = creerSpecialite("Fuite d'eau");
    chauffageId = creerSpecialite("Chauffage");
  }

  @Test
  void laRechercheNeRenvoieQueLesProfilsVerifies() {
    Long verifie = creerProfilVerifie("35600000000048", "Lyon", fuiteId);
    creerProfilEnAttente("55210055400013", "Lyon", fuiteId);

    PageResultat<ProfilArtisan> resultat =
        repository.rechercher(fuiteId, "lyon", new PageRequete(0, 10));

    assertThat(resultat.total()).isEqualTo(1);
    assertThat(resultat.elements()).extracting(ProfilArtisan::getId).containsExactly(verifie);
  }

  @Test
  void laRechercheFiltreParVilleEtParSpecialite() {
    Long lyonFuite = creerProfilVerifie("35600000000048", "Lyon", fuiteId);
    creerProfilVerifie("55210055400013", "Grenoble", fuiteId);
    creerProfilVerifie("45012345600029", "Lyon", chauffageId);

    PageResultat<ProfilArtisan> resultatLyon =
        repository.rechercher(fuiteId, "lyon", new PageRequete(0, 10));
    PageResultat<ProfilArtisan> resultatGrenoble =
        repository.rechercher(fuiteId, "grenoble", new PageRequete(0, 10));
    PageResultat<ProfilArtisan> resultatChauffage =
        repository.rechercher(chauffageId, "lyon", new PageRequete(0, 10));

    assertThat(resultatLyon.elements()).extracting(ProfilArtisan::getId).containsExactly(lyonFuite);
    assertThat(resultatGrenoble.total()).isEqualTo(1);
    assertThat(resultatChauffage.total()).isEqualTo(1);
  }

  @Test
  void laVilleSaisieAvecAccentsEtMajusculesEstRetrouvee() {
    Long profilId = creerProfilVerifie("35600000000048", "Saint-Étienne", fuiteId);

    PageResultat<ProfilArtisan> resultat =
        repository.rechercher(fuiteId, "saint-etienne", new PageRequete(0, 10));

    assertThat(resultat.elements()).extracting(ProfilArtisan::getId).containsExactly(profilId);
  }

  @Test
  void laRechercheEstPagineeEtTrieLesMieuxNotesDAbord() {
    Long premier = creerProfilVerifie("35600000000048", "Lyon", fuiteId);
    Long second = creerProfilVerifie("55210055400013", "Lyon", fuiteId);
    Long troisieme = creerProfilVerifie("45012345600029", "Lyon", fuiteId);

    PageResultat<ProfilArtisan> premierePage =
        repository.rechercher(fuiteId, "lyon", new PageRequete(0, 2));
    PageResultat<ProfilArtisan> secondePage =
        repository.rechercher(fuiteId, "lyon", new PageRequete(1, 2));

    assertThat(premierePage.total()).isEqualTo(3);
    assertThat(premierePage.elements())
        .extracting(ProfilArtisan::getId)
        .containsExactly(premier, second);
    assertThat(secondePage.total()).isEqualTo(3);
    assertThat(secondePage.elements()).extracting(ProfilArtisan::getId).containsExactly(troisieme);
  }

  @Test
  void laRechercheSansCorrespondanceRenvoieUnePageVide() {
    creerProfilVerifie("35600000000048", "Lyon", fuiteId);

    PageResultat<ProfilArtisan> resultat =
        repository.rechercher(fuiteId, "marseille", new PageRequete(0, 10));

    assertThat(resultat.total()).isZero();
    assertThat(resultat.elements()).isEmpty();
  }

  private Long creerProfilVerifie(String siret, String ville, Long specialiteId) {
    ProfilArtisan profil =
        new ProfilArtisan(creerUtilisateur(), "Plomberie Durand", siret, ville, "Artisan");
    profil.ajouterSpecialite(specialiteId, 4500L, 5);
    profil.verifier();
    return repository.sauvegarder(profil).getId();
  }

  private void creerProfilEnAttente(String siret, String ville, Long specialiteId) {
    ProfilArtisan profil =
        new ProfilArtisan(creerUtilisateur(), "Plomberie Durand", siret, ville, "Artisan");
    profil.ajouterSpecialite(specialiteId, 4500L, 5);
    repository.sauvegarder(profil);
  }

  private Long creerUtilisateur() {
    Instant dateCreation = Instant.parse("2026-11-24T10:00:00.000001Z");
    Utilisateur utilisateur =
        new Utilisateur(
            null,
            "recherche" + System.nanoTime() + "@example.com",
            "hash",
            "Petit",
            "Julie",
            null,
            Role.ARTISAN,
            StatutUtilisateur.ACTIF,
            dateCreation,
            dateCreation);
    return utilisateurRepository.sauvegarder(utilisateur).getId();
  }

  private Long creerSpecialite(String nom) {
    Instant dateCreation = Instant.parse("2026-11-24T09:30:00.654321Z");
    return specialiteRepository
        .sauvegarder(new Specialite(null, plomberieId, nom, null, dateCreation, dateCreation))
        .getId();
  }

  private CategorieMetier uneCategorie() {
    Instant dateCreation = Instant.parse("2026-11-24T09:00:00.000001Z");
    return new CategorieMetier(null, "Plomberie", null, dateCreation, dateCreation);
  }
}
