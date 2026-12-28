package fr.bahi27.persistence.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.catalog.DocumentVerification;
import fr.bahi27.domain.catalog.FormatDocument;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.persistence.PersistenceTestConfiguration;
import fr.bahi27.persistence.user.UtilisateurRepositoryJpa;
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
class DocumentVerificationRepositoryJpaTest {

  private static final Instant ENVOI = Instant.parse("2026-12-10T08:00:00.123456Z");

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private DocumentVerificationRepositoryJpa repository;
  @Autowired private ProfilArtisanRepositoryJpa profilRepository;
  @Autowired private UtilisateurRepositoryJpa utilisateurRepository;
  @Autowired private JdbcTemplate jdbcTemplate;

  private Long profilId;

  @BeforeEach
  void preparer() {
    jdbcTemplate.update("DELETE FROM document_verification");
    Long utilisateurId =
        utilisateurRepository
            .sauvegarder(
                new Utilisateur(
                    "doc" + System.nanoTime() + "@exemple.fr",
                    "hash",
                    "Martin",
                    "Paul",
                    null,
                    Role.ARTISAN))
            .getId();
    profilId =
        profilRepository
            .sauvegarder(
                new ProfilArtisan(utilisateurId, "Plomberie Durand", siretLibre(), "Lyon", null))
            .getId();
  }

  @Test
  void enregistre_relit_et_liste_les_documents_d_un_profil() {
    DocumentVerification premier = repository.sauvegarder(document("kbis.pdf", ENVOI));
    repository.sauvegarder(document("identite.png", ENVOI.plusSeconds(5)));

    DocumentVerification relu = repository.trouverParId(premier.getId()).orElseThrow();

    assertThat(relu.getNomFichier()).isEqualTo("kbis.pdf");
    assertThat(relu.getCleStockage()).isEqualTo(premier.getCleStockage());
    assertThat(relu.getTypeMime()).isEqualTo("application/pdf");
    assertThat(relu.getTailleOctets()).isEqualTo(2048);
    assertThat(relu.getEnvoyeLe()).isEqualTo(ENVOI);
    assertThat(repository.trouverParProfil(profilId))
        .extracting(DocumentVerification::getNomFichier)
        .containsExactly("kbis.pdf", "identite.png");
    assertThat(repository.trouverParProfil(profilId + 1000)).isEmpty();
  }

  @Test
  void trouve_les_documents_dont_la_suppression_est_echue() {
    DocumentVerification echu = document("echu.pdf", ENVOI);
    echu.planifierSuppression(ENVOI.plusSeconds(60));
    DocumentVerification futur = document("futur.pdf", ENVOI);
    futur.planifierSuppression(ENVOI.plusSeconds(3600));
    Long echuId = repository.sauvegarder(echu).getId();
    repository.sauvegarder(futur);
    repository.sauvegarder(document("en-cours.pdf", ENVOI));

    assertThat(repository.trouverASupprimer(ENVOI.plusSeconds(120), 10))
        .extracting(DocumentVerification::getId)
        .containsExactly(echuId);
    assertThat(repository.trouverASupprimer(ENVOI.plusSeconds(7200), 1)).hasSize(1);

    repository.supprimer(echuId);
    assertThat(repository.trouverParId(echuId)).isEmpty();
  }

  @Test
  void la_suppression_planifiee_est_enregistree() {
    DocumentVerification document = repository.sauvegarder(document("kbis.pdf", ENVOI));
    document.planifierSuppression(ENVOI.plusSeconds(60));

    repository.sauvegarder(document);

    assertThat(repository.trouverParId(document.getId()).orElseThrow().getSupprimerApres())
        .isEqualTo(ENVOI.plusSeconds(60));
  }

  @Test
  void la_base_refuse_un_type_inconnu_ou_un_profil_absent() {
    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    "INSERT INTO document_verification (profil_artisan_id, nom_fichier,"
                        + " cle_stockage, type_mime, taille_octets, envoye_le) VALUES (?, 'a',"
                        + " 'cle', 'text/html', 10, now())",
                    profilId))
        .isInstanceOf(DataIntegrityViolationException.class);
    assertThatThrownBy(
            () ->
                repository.sauvegarder(
                    new DocumentVerification(
                        profilId + 1000, "a.pdf", FormatDocument.PDF, 10, false, ENVOI)))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  private DocumentVerification document(String nom, Instant envoi) {
    return new DocumentVerification(profilId, nom, FormatDocument.PDF, 2048, false, envoi);
  }

  /** SIRET valide et different a chaque appel : prefixe variable, cle de Luhn calculee. */
  private static String siretLibre() {
    String debut = String.format("%013d", System.nanoTime() % 10_000_000_000_000L);
    for (int cle = 0; cle < 10; cle++) {
      String candidat = debut + cle;
      if (luhn(candidat)) {
        return candidat;
      }
    }
    throw new IllegalStateException();
  }

  private static boolean luhn(String numero) {
    int somme = 0;
    for (int i = 0; i < numero.length(); i++) {
      int chiffre = numero.charAt(numero.length() - 1 - i) - '0';
      if (i % 2 == 1) {
        chiffre = chiffre * 2 > 9 ? chiffre * 2 - 9 : chiffre * 2;
      }
      somme += chiffre;
    }
    return somme % 10 == 0;
  }
}
