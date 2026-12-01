package fr.bahi27.persistence.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.persistence.PersistenceTestConfiguration;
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
class TransactionSpringTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private TransactionSpring transaction;

  @Autowired private JdbcTemplate jdbcTemplate;

  @BeforeEach
  void viderLesTables() {
    jdbcTemplate.update("DELETE FROM utilisateur");
  }

  @Test
  void leResultatEstRenduEtLesEcrituresEnregistrees() {
    String resultat =
        transaction.executer(
            () -> {
              insererUtilisateur("premier@exemple.fr");
              return "fait";
            });

    assertThat(resultat).isEqualTo("fait");
    assertThat(nombreUtilisateurs()).isEqualTo(1);
  }

  @Test
  void uneExceptionAuMilieuAnnuleTout() {
    assertThatThrownBy(
            () ->
                transaction.executer(
                    () -> {
                      insererUtilisateur("premier@exemple.fr");
                      insererUtilisateur("second@exemple.fr");
                      throw new IllegalStateException("panne au milieu du cas d'usage");
                    }))
        .isInstanceOf(IllegalStateException.class);

    assertThat(nombreUtilisateurs()).isZero();
  }

  @Test
  void uneTransactionImbriqueeRejointLaPremiere() {
    // Si la transaction interne etait independante, sa ligne survivrait a l'echec externe.
    assertThatThrownBy(
            () ->
                transaction.executer(
                    () -> {
                      transaction.executer(
                          () -> {
                            insererUtilisateur("interne@exemple.fr");
                            return null;
                          });
                      throw new IllegalStateException("echec apres la transaction interne");
                    }))
        .isInstanceOf(IllegalStateException.class);

    assertThat(nombreUtilisateurs()).isZero();
  }

  private void insererUtilisateur(String email) {
    jdbcTemplate.update(
        "INSERT INTO utilisateur (email, mot_de_passe_hash, nom, prenom, role, statut, cree_le,"
            + " modifie_le) VALUES (?, 'hash', 'Nom', 'Prenom', 'CLIENT', 'ACTIF', now(), now())",
        email);
  }

  private int nombreUtilisateurs() {
    return jdbcTemplate.queryForObject("SELECT count(*) FROM utilisateur", Integer.class);
  }
}
