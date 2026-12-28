package fr.bahi27.web.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.application.catalog.CreationProfilCommand;
import fr.bahi27.application.catalog.DocumentVerificationService;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.catalog.VerificationArtisanService;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.user.Role;
import fr.bahi27.web.common.FakeAudit;
import fr.bahi27.web.common.FakeDocumentVerificationRepository;
import fr.bahi27.web.common.FakeProfilArtisanRepository;
import fr.bahi27.web.common.FakeSpecialiteRepository;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.RequetesDeTest;
import fr.bahi27.web.request.FakeFileStorage;
import fr.bahi27.web.request.TransactionDirecte;
import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;

class AdminArtisanControllerTest {

  private static final Long UTILISATEUR = 1L;
  private static final String SIRET = "10000000000008";
  private static final byte[] PDF = "%PDF-1.7\n".getBytes(StandardCharsets.US_ASCII);

  private final HttpServletRequest admin = RequetesDeTest.de(99L, Role.ADMIN);
  private DocumentVerificationService documents;
  private AdminArtisanController controller;
  private Long profilId;

  @BeforeEach
  void preparer() {
    FakeProfilArtisanRepository profils = new FakeProfilArtisanRepository();
    FakeDocumentVerificationRepository depot = new FakeDocumentVerificationRepository();
    FakeAudit audit = new FakeAudit();
    TransactionDirecte transaction = new TransactionDirecte();
    ProfilArtisanService service =
        new ProfilArtisanService(
            profils, new FakeSpecialiteRepository(), numeroSiret -> ResultatAnnuaire.ACTIF);
    documents =
        new DocumentVerificationService(
            profils, depot, new FakeFileStorage(), audit, transaction, contenu -> {});
    controller =
        new AdminArtisanController(
            service,
            new VerificationArtisanService(profils, depot, audit, transaction, Duration.ofDays(7)),
            documents);
    profilId =
        service
            .creer(
                UTILISATEUR,
                new CreationProfilCommand("Plomberie Durand", SIRET, "Marseille", null))
            .getId();
  }

  @Test
  void liste_les_profils_du_statut_demande() {
    PageReponse<ArtisanAVerifierReponse> enAttente =
        controller.lister(StatutVerification.EN_ATTENTE, 0, 20);

    assertEquals(1, enAttente.total());
    assertEquals(SIRET, enAttente.elements().getFirst().numeroSiret());
    assertEquals(ResultatAnnuaire.ACTIF, enAttente.elements().getFirst().resultatAnnuaire());
    assertEquals(0, controller.lister(StatutVerification.VERIFIE, 0, 20).total());
    assertThrows(
        RegleMetierException.class, () -> controller.lister(StatutVerification.VERIFIE, 0, 51));
  }

  /** Vue d'un autre role que le proprietaire : tout champ ajoute doit etre voulu. */
  @Test
  void la_vue_de_l_administrateur_a_exactement_ces_champs() {
    assertEquals(
        List.of(
            "id",
            "utilisateurId",
            "nomAffichage",
            "numeroSiret",
            "villeIntervention",
            "description",
            "statutVerification",
            "resultatAnnuaire",
            "creeLe",
            "specialites"),
        champs(ArtisanAVerifierReponse.class));
    assertEquals(
        List.of(
            "id",
            "nomFichier",
            "typeMime",
            "tailleOctets",
            "assurance",
            "envoyeLe",
            "supprimerApres"),
        champs(DocumentReponse.class));
  }

  @Test
  void verifie_un_profil_en_attente() {
    ProfilArtisanReponse reponse =
        controller.verifier(
            admin, profilId, new VerificationArtisanRequete(StatutVerification.VERIFIE));

    assertEquals(StatutVerification.VERIFIE, reponse.statutVerification());
  }

  @Test
  void refuse_un_profil_en_attente_avec_son_motif() {
    ProfilArtisanReponse reponse =
        controller.verifier(
            admin,
            profilId,
            new VerificationArtisanRequete(StatutVerification.REFUSE, "Kbis illisible"));

    assertEquals(StatutVerification.REFUSE, reponse.statutVerification());
    assertEquals("Kbis illisible", reponse.motifRefus());
  }

  @Test
  void refuse_une_seconde_verification_ou_un_refus_sans_motif() {
    assertThrows(
        RegleMetierException.class,
        () ->
            controller.verifier(
                admin, profilId, new VerificationArtisanRequete(StatutVerification.REFUSE)));
    controller.verifier(
        admin, profilId, new VerificationArtisanRequete(StatutVerification.VERIFIE));

    assertThrows(
        RegleMetierException.class,
        () ->
            controller.verifier(
                admin,
                profilId,
                new VerificationArtisanRequete(StatutVerification.REFUSE, "Kbis illisible")));
  }

  @Test
  void refuse_un_profil_inexistant() {
    assertThrows(
        RessourceIntrouvableException.class,
        () ->
            controller.verifier(
                admin, 999L, new VerificationArtisanRequete(StatutVerification.VERIFIE)));
    assertThrows(RessourceIntrouvableException.class, () -> controller.documents(999L));
  }

  @Test
  void telecharge_un_document_en_piece_jointe_sans_cache() throws Exception {
    Long documentId = documents.envoyer(new Acteur(UTILISATEUR, null), "kbis.pdf", PDF).getId();

    ResponseEntity<InputStreamResource> reponse =
        controller.telecharger(admin, profilId, documentId);

    assertEquals(1, controller.documents(profilId).size());
    assertEquals("application/pdf", reponse.getHeaders().getContentType().toString());
    assertEquals("nosniff", reponse.getHeaders().getFirst("X-Content-Type-Options"));
    assertEquals("no-store", reponse.getHeaders().getCacheControl());
    assertEquals(true, reponse.getHeaders().getContentDisposition().isAttachment());
    assertEquals("kbis.pdf", reponse.getHeaders().getContentDisposition().getFilename());
    assertEquals(PDF.length, reponse.getBody().getInputStream().readAllBytes().length);
  }

  private static List<String> champs(Class<? extends Record> type) {
    return Arrays.stream(type.getRecordComponents()).map(RecordComponent::getName).toList();
  }
}
