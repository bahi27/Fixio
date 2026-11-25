package fr.bahi27.persistence.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.catalog.CategorieMetier;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.persistence.PersistenceTestConfiguration;
import java.time.Instant;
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
class CategorieMetierRepositoryJpaTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private CategorieMetierRepositoryJpa repository;

  @Autowired private JdbcTemplate jdbcTemplate;

  @BeforeEach
  void viderLesTables() {
    jdbcTemplate.update("DELETE FROM artisan_specialite");
    jdbcTemplate.update("DELETE FROM profil_artisan");
    jdbcTemplate.update("DELETE FROM specialite");
    jdbcTemplate.update("DELETE FROM categorie_metier");
  }

  @Test
  void sauvegarderPuisRelireDonneLaMemeCategorie() {
    Instant dateCreation = Instant.parse("2026-11-24T09:15:00.123456Z");
    CategorieMetier categorie =
        new CategorieMetier(null, "Plomberie", "Tuyauterie", dateCreation, dateCreation);

    CategorieMetier enregistree = repository.sauvegarder(categorie);
    CategorieMetier relue = repository.trouverParId(enregistree.getId()).orElseThrow();

    assertThat(enregistree.getId()).isNotNull();
    assertThat(relue.getNom()).isEqualTo("Plomberie");
    assertThat(relue.getDescription()).isEqualTo("Tuyauterie");
    assertThat(relue.getCreeLe()).isEqualTo(dateCreation);
    assertThat(relue.getModifieLe()).isEqualTo(dateCreation);
  }

  @Test
  void unNomDejaUtiliseEstRefuse() {
    repository.sauvegarder(uneCategorie("Plomberie"));

    assertThatThrownBy(() -> repository.sauvegarder(uneCategorie("Plomberie")))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void trouverParNomRetrouveLaCategorie() {
    repository.sauvegarder(uneCategorie("Electricite"));

    assertThat(repository.trouverParNom("Electricite")).isPresent();
    assertThat(repository.trouverParNom("Menuiserie")).isEmpty();
  }

  @Test
  void trouverTousEstPagineEtTrieParNom() {
    repository.sauvegarder(uneCategorie("Serrurerie"));
    repository.sauvegarder(uneCategorie("Electricite"));
    repository.sauvegarder(uneCategorie("Menuiserie"));

    PageResultat<CategorieMetier> premierePage = repository.trouverTous(new PageRequete(0, 2));
    PageResultat<CategorieMetier> secondePage = repository.trouverTous(new PageRequete(1, 2));

    assertThat(premierePage.total()).isEqualTo(3);
    assertThat(premierePage.elements())
        .extracting(CategorieMetier::getNom)
        .containsExactly("Electricite", "Menuiserie");
    assertThat(secondePage.elements())
        .extracting(CategorieMetier::getNom)
        .containsExactly("Serrurerie");
  }

  private CategorieMetier uneCategorie(String nom) {
    Instant dateCreation = Instant.parse("2026-11-24T09:15:00.123456Z");
    return new CategorieMetier(null, nom, null, dateCreation, dateCreation);
  }
}
