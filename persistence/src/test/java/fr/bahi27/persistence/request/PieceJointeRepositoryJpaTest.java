package fr.bahi27.persistence.request;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.FormatImage;
import fr.bahi27.domain.request.LieuDemande;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.PieceJointe;
import fr.bahi27.persistence.PersistenceTestConfiguration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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
class PieceJointeRepositoryJpaTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  private static final Instant MAINTENANT = Instant.now().truncatedTo(ChronoUnit.MICROS);

  @Autowired private PieceJointeRepositoryJpa repository;
  @Autowired private DemandeRepositoryJpa demandeRepository;
  @Autowired private JdbcTemplate jdbcTemplate;

  private DonneesDeTest donnees;
  private Long demandeId;

  @BeforeEach
  void preparer() {
    donnees = new DonneesDeTest(jdbcTemplate);
    donnees.viderLesTables();
    demandeId = creerDemande();
  }

  @Test
  void sauvegarderPuisRelireDonneLaMemePiece() {
    PieceJointe piece = new PieceJointe(demandeId, "evier.png", FormatImage.PNG, 2048, MAINTENANT);

    PieceJointe relue =
        repository.trouverParId(repository.sauvegarder(piece).getId()).orElseThrow();

    assertThat(relue.getDemandeId()).isEqualTo(demandeId);
    assertThat(relue.getNomFichier()).isEqualTo("evier.png");
    assertThat(relue.getCleStockage()).isEqualTo(piece.getCleStockage());
    assertThat(relue.getTypeMime()).isEqualTo("image/png");
    assertThat(relue.getTailleOctets()).isEqualTo(2048L);
    assertThat(relue.getCreeLe()).isEqualTo(MAINTENANT);
  }

  @Test
  void lesPiecesDUneDemandeSontRenduesDansLOrdreDAjout() {
    Long premiere = repository.sauvegarder(piece(demandeId)).getId();
    Long seconde = repository.sauvegarder(piece(demandeId)).getId();
    repository.sauvegarder(piece(creerDemande()));

    assertThat(repository.trouverParDemande(demandeId))
        .extracting(PieceJointe::getId)
        .containsExactly(premiere, seconde);
  }

  @Test
  void unePieceSupprimeeNEstPlusTrouvee() {
    Long id = repository.sauvegarder(piece(demandeId)).getId();

    repository.supprimer(id);

    assertThat(repository.trouverParId(id)).isEmpty();
    assertThat(repository.trouverParDemande(demandeId)).isEmpty();
  }

  @Test
  void deuxPiecesNePartagentJamaisLaMemeCle() {
    PieceJointe premiere = repository.sauvegarder(piece(demandeId));
    PieceJointe copie =
        new PieceJointe(
            null,
            demandeId,
            "copie.png",
            premiere.getCleStockage(),
            "image/png",
            10L,
            MAINTENANT,
            MAINTENANT);

    assertThatThrownBy(() -> repository.sauvegarder(copie))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void unTypeOuUneTailleHorsBornesEstRefuseParLaBase() {
    Long id = repository.sauvegarder(piece(demandeId)).getId();

    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    "UPDATE piece_jointe SET type_mime = 'text/html' WHERE id = ?", id))
        .isInstanceOf(DataIntegrityViolationException.class);
    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    "UPDATE piece_jointe SET taille_octets = 5242881 WHERE id = ?", id))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  private Long creerDemande() {
    Demande demande =
        new Demande(
            donnees.creerUtilisateur("CLIENT"),
            donnees.specialites().getFirst(),
            new LieuDemande(1L, "75011", "Paris"),
            "Titre",
            "Description",
            1_000L,
            2_000L,
            NiveauUrgence.NORMALE,
            MAINTENANT.plus(7, ChronoUnit.DAYS),
            MAINTENANT);
    return demandeRepository.sauvegarder(demande).getId();
  }

  private static PieceJointe piece(Long demandeId) {
    return new PieceJointe(demandeId, "photo.jpg", FormatImage.JPEG, 1024, MAINTENANT);
  }
}
