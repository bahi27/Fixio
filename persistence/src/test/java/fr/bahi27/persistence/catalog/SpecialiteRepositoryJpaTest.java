package fr.bahi27.persistence.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.catalog.CategorieMetier;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.persistence.PersistenceTestConfiguration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(classes = PersistenceTestConfiguration.class)
@Testcontainers
class SpecialiteRepositoryJpaTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private SpecialiteRepositoryJpa repository;

  @Autowired private CategorieMetierRepositoryJpa categorieRepository;

  @Autowired private JdbcTemplate jdbcTemplate;

  private Long plomberieId;
  private Long electriciteId;

  @BeforeEach
  void viderLesTables() {
    jdbcTemplate.update("DELETE FROM artisan_specialite");
    jdbcTemplate.update("DELETE FROM profil_artisan");
    jdbcTemplate.update("DELETE FROM specialite");
    jdbcTemplate.update("DELETE FROM categorie_metier");
    plomberieId = categorieRepository.sauvegarder(uneCategorie("Plomberie")).getId();
    electriciteId = categorieRepository.sauvegarder(uneCategorie("Electricite")).getId();
  }

  @Test
  void sauvegarderPuisRelireDonneLaMemeSpecialite() {
    Instant dateCreation = Instant.parse("2026-11-24T09:30:00.654321Z");
    Specialite specialite =
        new Specialite(null, plomberieId, "Fuite d'eau", "Urgence", dateCreation, dateCreation);

    Specialite enregistree = repository.sauvegarder(specialite);
    Specialite relue = repository.trouverParId(enregistree.getId()).orElseThrow();

    assertThat(enregistree.getId()).isNotNull();
    assertThat(relue.getCategorieId()).isEqualTo(plomberieId);
    assertThat(relue.getNom()).isEqualTo("Fuite d'eau");
    assertThat(relue.getDescription()).isEqualTo("Urgence");
    assertThat(relue.getCreeLe()).isEqualTo(dateCreation);
  }

  @Test
  void uneCategorieInexistanteEstRefusee() {
    assertThatThrownBy(() -> repository.sauvegarder(uneSpecialite(999L, "Fuite d'eau")))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void deuxSpecialitesDeMemeNomDansLaMemeCategorieSontRefusees() {
    repository.sauvegarder(uneSpecialite(plomberieId, "Fuite d'eau"));

    assertThatThrownBy(() -> repository.sauvegarder(uneSpecialite(plomberieId, "Fuite d'eau")))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void leMemeNomPeutExisterDansDeuxCategories() {
    repository.sauvegarder(uneSpecialite(plomberieId, "Depannage"));
    repository.sauvegarder(uneSpecialite(electriciteId, "Depannage"));

    assertThat(repository.trouverTous(new PageRequete(0, 10)).elements()).hasSize(2);
  }

  @Test
  void trouverParCategorieNeRenvoieQueSesSpecialitesTrieesParNom() {
    repository.sauvegarder(uneSpecialite(plomberieId, "Sanitaire"));
    repository.sauvegarder(uneSpecialite(plomberieId, "Chauffage"));
    repository.sauvegarder(uneSpecialite(electriciteId, "Tableau"));

    PageResultat<Specialite> resultat =
        repository.trouverParCategorie(plomberieId, new PageRequete(0, 10));

    assertThat(resultat.total()).isEqualTo(2);
    assertThat(resultat.elements())
        .extracting(Specialite::getNom)
        .containsExactly("Chauffage", "Sanitaire");
  }

  @Test
  void trouverParCategorieEtNomNeConfondPasDeuxCategories() {
    repository.sauvegarder(uneSpecialite(plomberieId, "Depannage"));
    repository.sauvegarder(uneSpecialite(electriciteId, "Depannage"));

    assertThat(repository.trouverParCategorieEtNom(plomberieId, "Depannage"))
        .get()
        .extracting(Specialite::getCategorieId)
        .isEqualTo(plomberieId);
    assertThat(repository.trouverParCategorieEtNom(plomberieId, "Inexistante")).isEmpty();
  }

  @Test
  void trouverParCategorieEstPagine() {
    repository.sauvegarder(uneSpecialite(plomberieId, "Chauffage"));
    repository.sauvegarder(uneSpecialite(plomberieId, "Sanitaire"));
    repository.sauvegarder(uneSpecialite(plomberieId, "Tuyauterie"));

    PageResultat<Specialite> secondePage =
        repository.trouverParCategorie(plomberieId, new PageRequete(1, 2));

    assertThat(secondePage.total()).isEqualTo(3);
    assertThat(secondePage.elements()).extracting(Specialite::getNom).containsExactly("Tuyauterie");
  }

  @Test
  void trouverParIdsRenvoieLesSpecialitesDemandeesEtRienPourUneListeVide() {
    Specialite chauffage = repository.sauvegarder(uneSpecialite(plomberieId, "Chauffage"));
    Specialite sanitaire = repository.sauvegarder(uneSpecialite(plomberieId, "Sanitaire"));
    repository.sauvegarder(uneSpecialite(electriciteId, "Tableau"));

    assertThat(repository.trouverParIds(List.of(chauffage.getId(), sanitaire.getId())))
        .extracting(Specialite::getNom)
        .containsExactlyInAnyOrder("Chauffage", "Sanitaire");
    assertThat(repository.trouverParIds(List.of())).isEmpty();
  }

  private CategorieMetier uneCategorie(String nom) {
    Instant dateCreation = Instant.parse("2026-11-24T09:00:00.000001Z");
    return new CategorieMetier(null, nom, null, dateCreation, dateCreation);
  }

  private Specialite uneSpecialite(Long categorieId, String nom) {
    Instant dateCreation = Instant.parse("2026-11-24T09:30:00.654321Z");
    return new Specialite(null, categorieId, nom, null, dateCreation, dateCreation);
  }
}
