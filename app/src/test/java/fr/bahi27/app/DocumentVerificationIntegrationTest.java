package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.app.support.SiretsDeTest;
import fr.bahi27.application.catalog.DocumentVerificationService;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Documents de verification : envoyes par l'artisan, lus par l'ADMIN seul, jamais servis autrement,
 * supprimes apres la decision ; chaque acces sensible est journalise.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class DocumentVerificationIntegrationTest {

  private static final String PROFIL = "/api/artisans/moi/profil";
  private static final String DOCUMENTS = PROFIL + "/documents";
  private static final byte[] PDF =
      "%PDF-1.7\n% document de test\n".getBytes(StandardCharsets.US_ASCII);
  private static final Pattern ID = Pattern.compile("\"id\":(\\d+)");

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;
  @Autowired private JdbcTemplate jdbcTemplate;
  @Autowired private DocumentVerificationService documentService;

  @Value("${bahi27.verification.documents.dossier}")
  private String dossierPrive;

  private RequetesHttp requetes;
  private ComptesDeTest comptes;

  @BeforeEach
  void preparer() {
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
  }

  @Test
  void l_artisan_envoie_trois_documents_au_plus_reconnus_par_leur_contenu() throws Exception {
    String artisan = artisanAvecProfil("artisan.docs@exemple.fr");

    HttpResponse<String> envoi = envoyer(artisan, "../../Kbis 2026.pdf", PDF);
    assertThat(envoi.statusCode()).isEqualTo(201);
    assertThat(envoi.body())
        .contains("\"nomFichier\":\"Kbis 2026.pdf\"", "\"typeMime\":\"application/pdf\"")
        .doesNotContain("cle", "stockage");
    assertThat(envoyer(artisan, "faux.pdf", "<html>".getBytes(StandardCharsets.UTF_8)).statusCode())
        .isEqualTo(400);
    envoyer(artisan, "b.pdf", PDF);
    envoyer(artisan, "c.pdf", PDF);
    assertThat(envoyer(artisan, "d.pdf", PDF).statusCode()).isEqualTo(400);
    assertThat(requetes.envoyer("GET", DOCUMENTS, null, artisan).body())
        .contains("Kbis 2026.pdf", "b.pdf", "c.pdf")
        .doesNotContain("d.pdf");
  }

  @Test
  void le_fichier_est_range_dans_l_espace_prive_sous_une_cle_aleatoire() throws Exception {
    String artisan = artisanAvecProfil("artisan.prive@exemple.fr");
    Long documentId = id(envoyer(artisan, "kbis.pdf", PDF));

    String cle =
        jdbcTemplate.queryForObject(
            "SELECT cle_stockage FROM document_verification WHERE id = ?",
            String.class,
            documentId);

    Path fichier = Path.of(dossierPrive).resolve(cle);
    assertThat(fichier).exists();
    assertThat(Files.readAllBytes(fichier)).isEqualTo(PDF);
    assertThat(requetes.envoyer("GET", "/" + cle, null, artisan).statusCode()).isIn(401, 403, 404);
    assertThat(requetes.envoyer("GET", "/documents-verification/" + cle, null, null).statusCode())
        .isEqualTo(401);
  }

  @Test
  void seul_l_administrateur_lit_un_document_et_sa_lecture_est_journalisee() throws Exception {
    String artisan = artisanAvecProfil("artisan.lu@exemple.fr");
    Long profilId = profilId(artisan);
    Long documentId = id(envoyer(artisan, "kbis.pdf", PDF));
    String admin = comptes.connecterAdministrateur("admin.docs@exemple.fr");
    String client = comptes.inscrireEtConnecter("client.docs@exemple.fr", "CLIENT");
    String contenu = "/api/admin/artisans/" + profilId + "/documents/" + documentId + "/contenu";

    HttpResponse<byte[]> lecture = requetes.telecharger(contenu, admin);

    assertThat(lecture.statusCode()).isEqualTo(200);
    assertThat(lecture.body()).isEqualTo(PDF);
    assertThat(lecture.headers().firstValue("Content-Disposition").orElseThrow())
        .startsWith("attachment");
    assertThat(lecture.headers().firstValue("X-Content-Type-Options")).contains("nosniff");
    assertThat(lecture.headers().firstValue("Cache-Control")).contains("no-store");
    assertThat(requetes.telecharger(contenu, artisan).statusCode()).isEqualTo(403);
    assertThat(requetes.telecharger(contenu, client).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyer("GET", contenu, null, null).statusCode()).isEqualTo(401);
    assertThat(journal(admin, "DOCUMENT_CONSULTE", documentId)).contains("\"total\":1");
    assertThat(journal(admin, "DOCUMENT_ENVOYE", documentId)).contains("\"total\":1");
  }

  @Test
  void le_document_d_un_autre_est_introuvable() throws Exception {
    String proprietaire = artisanAvecProfil("artisan.proprietaire@exemple.fr");
    String autre = artisanAvecProfil("artisan.autre@exemple.fr");
    Long documentId = id(envoyer(proprietaire, "kbis.pdf", PDF));
    String admin = comptes.connecterAdministrateur("admin.autre.profil@exemple.fr");

    assertThat(requetes.envoyer("DELETE", DOCUMENTS + "/" + documentId, null, autre).statusCode())
        .isEqualTo(404);
    assertThat(requetes.envoyer("GET", DOCUMENTS, null, autre).body()).isEqualTo("[]");
    String chemin =
        "/api/admin/artisans/" + profilId(autre) + "/documents/" + documentId + "/contenu";
    assertThat(requetes.telecharger(chemin, admin).statusCode()).isEqualTo(404);
    assertThat(
            requetes
                .envoyer("GET", "/api/admin/artisans/999999/documents", null, admin)
                .statusCode())
        .isEqualTo(404);
  }

  @Test
  void un_refus_exige_un_motif_que_l_artisan_lit_puis_il_demande_un_nouvel_examen()
      throws Exception {
    String artisan = artisanAvecProfil("artisan.refuse@exemple.fr");
    Long profilId = profilId(artisan);
    String admin = comptes.connecterAdministrateur("admin.refus@exemple.fr");

    assertThat(decider(admin, profilId, "{\"statut\":\"REFUSE\"}").statusCode()).isEqualTo(400);
    assertThat(
            decider(
                    admin,
                    profilId,
                    "{\"statut\":\"REFUSE\",\"motif\":\"%s\"}".formatted("x".repeat(501)))
                .statusCode())
        .isEqualTo(400);
    assertThat(
            decider(admin, profilId, "{\"statut\":\"REFUSE\",\"motif\":\"Kbis de plus de 3 mois\"}")
                .statusCode())
        .isEqualTo(200);

    assertThat(requetes.envoyer("GET", PROFIL, null, artisan).body())
        .contains("\"statutVerification\":\"REFUSE\"", "\"motifRefus\":\"Kbis de plus de 3 mois\"");
    assertThat(envoyer(artisan, "nouveau.pdf", PDF).statusCode()).isEqualTo(400);
    assertThat(journal(admin, "ARTISAN_REFUSE", profilId))
        .contains("motif fourni")
        .doesNotContain("Kbis de plus de 3 mois");
    HttpResponse<String> reexamen = requetes.envoyer("POST", PROFIL + "/reexamen", null, artisan);
    assertThat(reexamen.statusCode()).isEqualTo(200);
    assertThat(reexamen.body())
        .contains("\"statutVerification\":\"EN_ATTENTE\"", "\"motifRefus\":null");
    assertThat(envoyer(artisan, "nouveau.pdf", PDF).statusCode()).isEqualTo(201);
    assertThat(requetes.envoyer("POST", PROFIL + "/reexamen", null, artisan).statusCode())
        .isEqualTo(400);
  }

  @Test
  void apres_la_decision_les_documents_sont_supprimes_a_echeance() throws Exception {
    String artisan = artisanAvecProfil("artisan.purge@exemple.fr");
    Long profilId = profilId(artisan);
    Long documentId = id(envoyer(artisan, "kbis.pdf", PDF));
    String cle =
        jdbcTemplate.queryForObject(
            "SELECT cle_stockage FROM document_verification WHERE id = ?",
            String.class,
            documentId);
    String admin = comptes.connecterAdministrateur("admin.purge@exemple.fr");

    assertThat(decider(admin, profilId, "{\"statut\":\"VERIFIE\"}").statusCode()).isEqualTo(200);
    assertThat(requetes.envoyer("GET", DOCUMENTS, null, artisan).body())
        .contains("\"supprimerApres\":\"");
    jdbcTemplate.update(
        "UPDATE document_verification SET supprimer_apres = now() - interval '1 minute'"
            + " WHERE id = ?",
        documentId);

    assertThat(documentService.purgerLesDocumentsEchus()).isGreaterThanOrEqualTo(1);

    assertThat(Path.of(dossierPrive).resolve(cle)).doesNotExist();
    assertThat(requetes.envoyer("GET", DOCUMENTS, null, artisan).body()).isEqualTo("[]");
    assertThat(journal(admin, "DOCUMENT_PURGE", documentId)).contains("\"acteurId\":null");
  }

  @Test
  void l_attestation_d_assurance_s_envoie_apres_la_decision_et_l_admin_seul_la_lit()
      throws Exception {
    String artisan = artisanAvecProfil("artisan.attestation@exemple.fr");
    Long profilId = profilId(artisan);
    String admin = comptes.connecterAdministrateur("admin.attestation@exemple.fr");
    envoyerAttestation(artisan, "2026.pdf");

    assertThat(decider(admin, profilId, "{\"statut\":\"VERIFIE\"}").statusCode()).isEqualTo(200);
    HttpResponse<String> nouvelle = envoyerAttestation(artisan, "2027.pdf");

    assertThat(nouvelle.statusCode()).isEqualTo(201);
    assertThat(requetes.envoyer("GET", DOCUMENTS, null, artisan).body())
        .contains("2027.pdf", "\"assurance\":true", "\"supprimerApres\":null")
        .doesNotContain("2026.pdf");
    String contenu = "/api/admin/artisans/" + profilId + "/documents/" + id(nouvelle) + "/contenu";
    assertThat(requetes.telecharger(contenu, admin).statusCode()).isEqualTo(200);
    assertThat(requetes.telecharger(contenu, artisan).statusCode()).isEqualTo(403);
    assertThat(envoyerAttestation(null, "2027.pdf").statusCode()).isEqualTo(401);
  }

  private HttpResponse<String> envoyerAttestation(String jeton, String nom) throws Exception {
    return requetes.envoyerFichier(
        DOCUMENTS + "?assurance=true", nom, "application/pdf", PDF, jeton);
  }

  @Test
  void sans_profil_ni_bon_role_aucun_document() throws Exception {
    String sansProfil = comptes.inscrireEtConnecter("artisan.sans.profil@exemple.fr", "ARTISAN");
    String client = comptes.inscrireEtConnecter("client.sans.droit@exemple.fr", "CLIENT");

    assertThat(envoyer(sansProfil, "kbis.pdf", PDF).statusCode()).isEqualTo(404);
    assertThat(envoyer(client, "kbis.pdf", PDF).statusCode()).isEqualTo(403);
    assertThat(envoyer(null, "kbis.pdf", PDF).statusCode()).isEqualTo(401);
    assertThat(requetes.envoyer("POST", PROFIL + "/reexamen", null, client).statusCode())
        .isEqualTo(403);
  }

  private String artisanAvecProfil(String email) throws Exception {
    String jeton = comptes.inscrireEtConnecter(email, "ARTISAN");
    HttpResponse<String> creation =
        requetes.envoyer(
            "POST",
            PROFIL,
            """
            {"nomAffichage":"Plomberie Test","numeroSiret":"%s","villeIntervention":"Lyon"}
            """
                .formatted(SiretsDeTest.unique()),
            jeton);
    assertThat(creation.statusCode()).isEqualTo(201);
    return jeton;
  }

  private Long profilId(String jeton) throws Exception {
    return id(requetes.envoyer("GET", PROFIL, null, jeton));
  }

  private HttpResponse<String> envoyer(String jeton, String nom, byte[] contenu) throws Exception {
    return requetes.envoyerFichier(DOCUMENTS, nom, "application/pdf", contenu, jeton);
  }

  private HttpResponse<String> decider(String admin, Long profilId, String corps) throws Exception {
    return requetes.envoyer(
        "PUT", "/api/admin/artisans/" + profilId + "/verification", corps, admin);
  }

  private String journal(String admin, String action, Long cibleId) throws Exception {
    return requetes
        .envoyer("GET", "/api/admin/audit?action=" + action + "&cibleId=" + cibleId, null, admin)
        .body();
  }

  private static Long id(HttpResponse<String> reponse) {
    Matcher trouveur = ID.matcher(reponse.body());
    assertThat(trouveur.find()).as("identifiant dans %s", reponse.body()).isTrue();
    return Long.valueOf(trouveur.group(1));
  }
}
