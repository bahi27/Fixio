package fr.bahi27.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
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
class MigrationFlywayTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private JdbcTemplate jdbcTemplate;

  @Test
  void flywayAppliqueLesMigrationsAuDemarrage() {
    Integer tables =
        jdbcTemplate.queryForObject(
            "SELECT count(*) FROM information_schema.tables WHERE table_name ="
                + " 'flyway_schema_history'",
            Integer.class);

    List<String> versionsAppliquees =
        jdbcTemplate.queryForList(
            "SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank",
            String.class);

    assertThat(tables).isEqualTo(1);
    assertThat(versionsAppliquees)
        .containsExactly(
            "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12", "13", "14", "15", "16",
            "17", "18", "19", "20", "21", "22", "23", "24", "25", "26", "27", "28", "29", "30",
            "31", "32", "33", "34", "35");
  }

  @Test
  void laColonneNomAffichageEstObligatoireSurLeProfilArtisan() {
    // Une base existante ne doit jamais contenir un profil sans nom public.
    String nullable =
        jdbcTemplate.queryForObject(
            "SELECT is_nullable FROM information_schema.columns"
                + " WHERE table_name = 'profil_artisan' AND column_name = 'nom_affichage'",
            String.class);

    assertThat(nullable).isEqualTo("NO");
  }

  @Test
  void lesCategoriesEtSpecialitesDeDepartSontPresentes() {
    Integer categories =
        jdbcTemplate.queryForObject("SELECT count(*) FROM categorie_metier", Integer.class);
    Integer specialites =
        jdbcTemplate.queryForObject("SELECT count(*) FROM specialite", Integer.class);
    String categorieDeLaFuite =
        jdbcTemplate.queryForObject(
            "SELECT c.nom FROM specialite s JOIN categorie_metier c ON c.id = s.categorie_id"
                + " WHERE s.nom = 'Fuite d''eau'",
            String.class);

    // 15 domaines et la categorie Autre (V27).
    assertThat(categories).isEqualTo(16);
    // 46 metiers precis (V5, V23), un metier general par domaine (V26, dont un existait deja) et
    // le metier Autre (V27).
    assertThat(specialites).isEqualTo(61);
    assertThat(categorieDeLaFuite).isEqualTo("Plomberie");
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(DISTINCT categorie_id) FROM specialite WHERE generale",
                Integer.class))
        .isEqualTo(categories);
  }

  @Test
  void laTableUtilisateurVientDeLaMigration() {
    Integer colonnes =
        jdbcTemplate.queryForObject(
            "SELECT count(*) FROM information_schema.columns WHERE table_name = 'utilisateur'",
            Integer.class);

    // 10 colonnes de V2 + nb_echecs_connexion et verrouille_jusqua (V3) + email_confirme_le (V14)
    // + photo_cle, photo_type_mime et photo_taille_octets (V32).
    assertThat(colonnes).isEqualTo(16);
  }
}
