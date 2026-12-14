package fr.bahi27.persistence.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.user.Adresse;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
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
class AdresseRepositoryJpaTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private AdresseRepositoryJpa repository;

  @Autowired private UtilisateurRepositoryJpa utilisateurRepository;

  @Autowired private JdbcTemplate jdbcTemplate;

  @BeforeEach
  void viderLesTables() {
    jdbcTemplate.update("DELETE FROM adresse");
    jdbcTemplate.update("DELETE FROM utilisateur");
  }

  @Test
  void sauvegarderPuisRelireDonneLaMemeAdresse() {
    Long utilisateurId = creerUtilisateur();
    Instant dateCreation = Instant.parse("2026-03-05T08:30:00.654321Z");
    Adresse adresse =
        new Adresse(
            null,
            utilisateurId,
            "12 rue des Lilas",
            "75011",
            "Paris",
            "France",
            true,
            dateCreation,
            dateCreation);

    Adresse enregistree = repository.sauvegarder(adresse);
    List<Adresse> adresses = repository.trouverParUtilisateur(utilisateurId);

    assertThat(enregistree.getId()).isNotNull();
    assertThat(adresses).hasSize(1);
    Adresse relue = adresses.getFirst();
    assertThat(relue.getUtilisateurId()).isEqualTo(utilisateurId);
    assertThat(relue.getRue()).isEqualTo("12 rue des Lilas");
    assertThat(relue.getCodePostal()).isEqualTo("75011");
    assertThat(relue.getVille()).isEqualTo("Paris");
    assertThat(relue.getPays()).isEqualTo("France");
    assertThat(relue.estParDefaut()).isTrue();
    assertThat(relue.getCreeLe()).isEqualTo(dateCreation);
    assertThat(relue.getModifieLe()).isEqualTo(dateCreation);
  }

  @Test
  void trouverParUtilisateurNeRenvoieQueSesAdresses() {
    Long premierId = creerUtilisateur();
    Long secondId = creerUtilisateur();
    repository.sauvegarder(uneAdresse(premierId, false));
    repository.sauvegarder(uneAdresse(secondId, true));

    assertThat(repository.trouverParUtilisateur(premierId))
        .extracting(Adresse::getUtilisateurId)
        .containsExactly(premierId);
  }

  @Test
  void uneAdresseSupprimeeSortDeLaListeMaisResteLisibleParSonIdentifiant() {
    Long utilisateurId = creerUtilisateur();
    Adresse enregistree = repository.sauvegarder(uneAdresse(utilisateurId, false));

    Instant suppression = Instant.parse("2026-04-01T09:00:00.123456Z");
    enregistree.supprimer(suppression);
    repository.sauvegarder(enregistree);

    assertThat(repository.trouverParUtilisateur(utilisateurId)).isEmpty();
    Adresse relue = repository.trouverParId(enregistree.getId()).orElseThrow();
    assertThat(relue.getSupprimeeLe()).isEqualTo(suppression);
    assertThat(relue.getRue()).isEqualTo("3 avenue du Port");
  }

  @Test
  void adresseSansUtilisateurExistantEstRefusee() {
    assertThatThrownBy(() -> repository.sauvegarder(uneAdresse(999L, false)))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void anonymiserUneAdresseSupprimeeEffaceSaRueEnBase() {
    Long utilisateurId = creerUtilisateur();
    Adresse supprimee = repository.sauvegarder(uneAdresse(utilisateurId, false));
    supprimee.supprimer(Instant.now());
    repository.sauvegarder(supprimee);
    repository.sauvegarder(uneAdresse(utilisateurId, true));

    for (Adresse adresse : repository.trouverToutesParUtilisateur(utilisateurId)) {
      adresse.anonymiser(Instant.now());
      repository.sauvegarder(adresse);
    }

    assertThat(repository.trouverParUtilisateur(utilisateurId)).isEmpty();
    assertThat(
            jdbcTemplate.queryForList(
                "SELECT rue FROM adresse WHERE utilisateur_id = ?", String.class, utilisateurId))
        .containsExactly(Adresse.RUE_SUPPRIMEE, Adresse.RUE_SUPPRIMEE);
  }

  private Long creerUtilisateur() {
    Instant dateCreation = Instant.parse("2026-03-05T08:00:00.000001Z");
    Utilisateur utilisateur =
        new Utilisateur(
            null,
            "client" + System.nanoTime() + "@example.com",
            "hash",
            "Durand",
            "Lea",
            null,
            Role.CLIENT,
            StatutUtilisateur.ACTIF,
            dateCreation,
            dateCreation);
    return utilisateurRepository.sauvegarder(utilisateur).getId();
  }

  private Adresse uneAdresse(Long utilisateurId, boolean parDefaut) {
    Instant dateCreation = Instant.parse("2026-03-05T08:30:00.654321Z");
    return new Adresse(
        null,
        utilisateurId,
        "3 avenue du Port",
        "13002",
        "Marseille",
        "France",
        parDefaut,
        dateCreation,
        dateCreation);
  }
}
