package fr.bahi27.web.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.application.catalog.CreationProfilCommand;
import fr.bahi27.application.catalog.DocumentVerificationService;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.catalog.VerificationArtisanService;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.user.Role;
import fr.bahi27.web.common.FakeAudit;
import fr.bahi27.web.common.FakeDocumentVerificationRepository;
import fr.bahi27.web.common.FakeProfilArtisanRepository;
import fr.bahi27.web.common.FakeSpecialiteRepository;
import fr.bahi27.web.common.RequetesDeTest;
import fr.bahi27.web.request.FakeFileStorage;
import fr.bahi27.web.request.TransactionDirecte;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class DocumentArtisanControllerTest {

  private static final Long ARTISAN = 5L;
  private static final byte[] PDF = "%PDF-1.7\n".getBytes(StandardCharsets.US_ASCII);

  private final HttpServletRequest artisan = RequetesDeTest.de(ARTISAN, Role.ARTISAN);
  private VerificationArtisanService verification;
  private DocumentArtisanController controller;
  private Long profilId;

  @BeforeEach
  void preparer() {
    FakeProfilArtisanRepository profils = new FakeProfilArtisanRepository();
    FakeDocumentVerificationRepository depot = new FakeDocumentVerificationRepository();
    FakeAudit audit = new FakeAudit();
    TransactionDirecte transaction = new TransactionDirecte();
    verification =
        new VerificationArtisanService(profils, depot, audit, transaction, Duration.ofDays(7));
    controller =
        new DocumentArtisanController(
            new DocumentVerificationService(
                profils, depot, new FakeFileStorage(), audit, transaction, contenu -> {}),
            verification);
    profilId =
        new ProfilArtisanService(
                profils, new FakeSpecialiteRepository(), numeroSiret -> ResultatAnnuaire.ACTIF)
            .creer(ARTISAN, new CreationProfilCommand("Serrurerie", "10000000000008", "Lyon", null))
            .getId();
  }

  @Test
  void envoie_liste_puis_retire_un_document() {
    DocumentReponse envoye =
        controller.envoyer(
            artisan, new MockMultipartFile("fichier", "../kbis.pdf", "image/png", PDF), false);

    assertEquals("kbis.pdf", envoye.nomFichier());
    assertEquals("application/pdf", envoye.typeMime());
    assertNull(envoye.supprimerApres());
    assertEquals(1, controller.lister(artisan).size());
    controller.supprimer(artisan, envoye.id());
    assertEquals(0, controller.lister(artisan).size());
  }

  @Test
  void l_attestation_d_assurance_remplace_la_precedente() {
    MockMultipartFile fichier = new MockMultipartFile("fichier", "a.pdf", "application/pdf", PDF);
    controller.envoyer(artisan, fichier, true);

    DocumentReponse nouvelle = controller.envoyer(artisan, fichier, true);

    assertEquals(java.util.List.of(nouvelle), controller.lister(artisan));
    assertEquals(true, nouvelle.assurance());
  }

  @Test
  void un_fichier_illisible_est_une_erreur_technique() {
    MockMultipartFile illisible =
        new MockMultipartFile("fichier", "kbis.pdf", "application/pdf", PDF) {
          @Override
          public byte[] getBytes() throws IOException {
            throw new IOException("flux coupe");
          }

          @Override
          public InputStream getInputStream() throws IOException {
            throw new IOException("flux coupe");
          }
        };

    assertThrows(UncheckedIOException.class, () -> controller.envoyer(artisan, illisible, false));
  }

  @Test
  void demande_un_nouvel_examen_apres_un_refus() {
    verification.decider(
        new Acteur(99L, null), profilId, StatutVerification.REFUSE, "Kbis illisible");

    ProfilArtisanReponse reponse = controller.demanderReexamen(artisan);

    assertEquals(StatutVerification.EN_ATTENTE, reponse.statutVerification());
    assertNull(reponse.motifRefus());
    assertThrows(RegleMetierException.class, () -> controller.demanderReexamen(artisan));
  }
}
