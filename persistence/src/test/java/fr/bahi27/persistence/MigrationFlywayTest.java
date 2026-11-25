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
    assertThat(versionsAppliquees).containsExactly("1", "2", "3", "4");
  }

  @Test
  void laTableUtilisateurVientDeLaMigration() {
    Integer colonnes =
        jdbcTemplate.queryForObject(
            "SELECT count(*) FROM information_schema.columns WHERE table_name = 'utilisateur'",
            Integer.class);

    // 10 colonnes de V2 + nb_echecs_connexion et verrouille_jusqua ajoutees par V3.
    assertThat(colonnes).isEqualTo(12);
  }
}
