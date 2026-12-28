package fr.bahi27.persistence.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.user.PhotoProfil;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.persistence.PersistenceTestConfiguration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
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
class UtilisateurRepositoryJpaTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private UtilisateurRepositoryJpa repository;

  @Autowired private JdbcTemplate jdbcTemplate;

  @BeforeEach
  void viderLesTables() {
    jdbcTemplate.update("DELETE FROM adresse");
    jdbcTemplate.update("DELETE FROM utilisateur");
  }

  @Test
  void sauvegarderPuisRelireDonneLeMemeUtilisateur() {
    Instant dateCreation = Instant.parse("2026-01-10T09:00:00.123456Z");
    Utilisateur utilisateur =
        new Utilisateur(
            null,
            "Marie.Dupont@EXAMPLE.com",
            "hash-bcrypt",
            "Dupont",
            "Marie",
            "0611223344",
            Role.CLIENT,
            StatutUtilisateur.ACTIF,
            dateCreation,
            dateCreation);

    Utilisateur enregistre = repository.sauvegarder(utilisateur);
    Utilisateur relu = repository.trouverParId(enregistre.getId()).orElseThrow();

    assertThat(enregistre.getId()).isNotNull();
    assertThat(relu.getEmail()).isEqualTo("marie.dupont@example.com");
    assertThat(relu.getMotDePasseHash()).isEqualTo("hash-bcrypt");
    assertThat(relu.getNom()).isEqualTo("Dupont");
    assertThat(relu.getPrenom()).isEqualTo("Marie");
    assertThat(relu.getTelephone()).isEqualTo("0611223344");
    assertThat(relu.getRole()).isEqualTo(Role.CLIENT);
    assertThat(relu.getStatut()).isEqualTo(StatutUtilisateur.ACTIF);
    assertThat(relu.getCreeLe()).isEqualTo(dateCreation);
    assertThat(relu.getModifieLe()).isEqualTo(dateCreation);
  }

  @Test
  void laPhotoEstRelueParLotPuisRetiree() {
    Utilisateur artisan = repository.sauvegarder(unArtisan("photo@example.com"));
    Utilisateur sansPhoto = repository.sauvegarder(unArtisan("initiales@example.com"));
    PhotoProfil photo = PhotoProfil.nouvelle("image/webp", 1234L);
    artisan.changerPhoto(photo);
    repository.sauvegarder(artisan);

    assertThat(repository.trouverParIds(List.of(artisan.getId(), sansPhoto.getId(), 999_999L)))
        .extracting(Utilisateur::getPhoto)
        .containsExactlyInAnyOrder(Optional.of(photo), Optional.empty());
    assertThat(repository.existePhoto(photo.cleStockage())).isTrue();

    artisan.changerPhoto(null);
    repository.sauvegarder(artisan);

    assertThat(repository.trouverParId(artisan.getId()).orElseThrow().getPhoto()).isEmpty();
    assertThat(repository.existePhoto(photo.cleStockage())).isFalse();
  }

  @Test
  void trouverParEmailRetrouveLUtilisateurEnregistre() {
    repository.sauvegarder(unArtisan("artisan@example.com"));

    assertThat(repository.trouverParEmail("artisan@example.com"))
        .get()
        .extracting(Utilisateur::getRole)
        .isEqualTo(Role.ARTISAN);
  }

  @Test
  void trouverParEmailInconnuRenvoieVide() {
    assertThat(repository.trouverParEmail("personne@example.com")).isEmpty();
  }

  @Test
  void trouverParIdInconnuRenvoieVide() {
    assertThat(repository.trouverParId(999L)).isEmpty();
  }

  @Test
  void emailDejaUtiliseEstRefuse() {
    repository.sauvegarder(unArtisan("doublon@example.com"));

    assertThatThrownBy(() -> repository.sauvegarder(unArtisan("doublon@example.com")))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  private Utilisateur unArtisan(String email) {
    Instant dateCreation = Instant.parse("2026-02-01T10:15:30.000001Z");
    return new Utilisateur(
        null,
        email,
        "hash",
        "Martin",
        "Paul",
        null,
        Role.ARTISAN,
        StatutUtilisateur.ACTIF,
        dateCreation,
        dateCreation);
  }
}
