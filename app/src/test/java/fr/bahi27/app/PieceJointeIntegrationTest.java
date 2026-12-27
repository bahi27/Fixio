package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.ImagesDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Pieces jointes par HTTP, sans profil. Seul le dossier de stockage change : le lancement reel le
 * recoit aussi par cette propriete (variable BAHI27_STOCKAGE_DOSSIER).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class PieceJointeIntegrationTest {

  private static final Path DOSSIER = dossierTemporaire();
  private static final byte[] PNG = ImagesDeTest.png();
  private static final byte[] GIF = "GIF89a......".getBytes(StandardCharsets.ISO_8859_1);
  private static final byte[] TEXTE = "un texte, pas une image".getBytes(StandardCharsets.UTF_8);

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @DynamicPropertySource
  static void dossierDeStockage(DynamicPropertyRegistry registre) {
    registre.add("bahi27.stockage.dossier", DOSSIER::toString);
  }

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;

  private RequetesHttp requetes;
  private ComptesDeTest comptes;
  private Long specialiteId;

  @BeforeEach
  void preparer() throws Exception {
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    specialiteId = comptes.specialite(0);
  }

  @Test
  void ajouter_lister_telecharger_puis_supprimer_une_image() throws Exception {
    String client = comptes.inscrireEtConnecter("pj.parcours@exemple.fr", "CLIENT");
    String pieces = pieces(client);

    HttpResponse<String> ajout =
        requetes.envoyerFichier(pieces, "evier.png", "image/png", PNG, client);
    assertThat(ajout.statusCode()).isEqualTo(201);
    assertThat(ajout.body()).contains("\"typeMime\":\"image/png\"").doesNotContain("cleStockage");
    Long pieceId = ComptesDeTest.premierId(ajout.body());
    assertThat(requetes.envoyer("GET", pieces, null, client).body()).contains("evier.png");

    HttpResponse<byte[]> contenu =
        requetes.telecharger(pieces + "/" + pieceId + "/contenu", client);
    assertThat(contenu.statusCode()).isEqualTo(200);
    assertThat(contenu.body()).isEqualTo(PNG);
    assertThat(contenu.headers().firstValue("Content-Type")).hasValue("image/png");
    assertThat(contenu.headers().firstValue("X-Content-Type-Options")).hasValue("nosniff");
    assertThat(contenu.headers().firstValue("Content-Disposition").orElseThrow())
        .startsWith("attachment");

    assertThat(requetes.envoyer("DELETE", pieces + "/" + pieceId, null, client).statusCode())
        .isEqualTo(204);
    assertThat(requetes.envoyer("GET", pieces, null, client).body()).isEqualTo("[]");
  }

  @Test
  void le_contenu_decide_pas_l_extension_ni_le_type_annonce() throws Exception {
    String client = comptes.inscrireEtConnecter("pj.type@exemple.fr", "CLIENT");
    String pieces = pieces(client);

    assertThat(
            requetes.envoyerFichier(pieces, "photo.png", "image/png", TEXTE, client).statusCode())
        .isEqualTo(400);
    assertThat(requetes.envoyerFichier(pieces, "anim.gif", "image/gif", GIF, client).statusCode())
        .isEqualTo(400);
    HttpResponse<String> deguisee =
        requetes.envoyerFichier(pieces, "page.html", "text/html", PNG, client);
    assertThat(deguisee.statusCode()).isEqualTo(201);
    assertThat(deguisee.body()).contains("\"typeMime\":\"image/png\"");
  }

  @Test
  void une_image_abimee_est_refusee() throws Exception {
    String client = comptes.inscrireEtConnecter("pj.abimee@exemple.fr", "CLIENT");
    byte[] signatureSeule = Arrays.copyOf(PNG, 12);

    HttpResponse<String> reponse =
        requetes.envoyerFichier(pieces(client), "a.png", "image/png", signatureSeule, client);

    assertThat(reponse.statusCode()).isEqualTo(400);
    assertThat(reponse.body()).contains("illisible");
  }

  @Test
  void la_position_gps_d_une_photo_n_est_ni_stockee_ni_renvoyee() throws Exception {
    String client = comptes.inscrireEtConnecter("pj.gps@exemple.fr", "CLIENT");
    String pieces = pieces(client);
    byte[] photo = ImagesDeTest.jpegAvecPosition();
    assertThat(texte(photo)).contains(ImagesDeTest.SECRET_GPS);

    HttpResponse<String> ajout =
        requetes.envoyerFichier(pieces, "jardin.jpg", "image/jpeg", photo, client);

    assertThat(ajout.statusCode()).isEqualTo(201);
    String chemin = pieces + "/" + ComptesDeTest.premierId(ajout.body()) + "/contenu";
    assertThat(texte(requetes.telecharger(chemin, client).body()))
        .doesNotContain(ImagesDeTest.SECRET_GPS, "Exif");
    try (Stream<Path> fichiers = Files.list(DOSSIER)) {
      for (Path fichier : fichiers.toList()) {
        assertThat(texte(Files.readAllBytes(fichier))).doesNotContain(ImagesDeTest.SECRET_GPS);
      }
    }
  }

  private static String texte(byte[] contenu) {
    return new String(contenu, StandardCharsets.ISO_8859_1);
  }

  @Test
  void un_fichier_trop_gros_est_refuse_avec_413() throws Exception {
    String client = comptes.inscrireEtConnecter("pj.gros@exemple.fr", "CLIENT");
    byte[] tropGros = Arrays.copyOf(PNG, 5 * 1024 * 1024 + 1);

    HttpResponse<String> reponse =
        requetes.envoyerFichier(pieces(client), "gros.png", "image/png", tropGros, client);

    assertThat(reponse.statusCode()).isEqualTo(413);
  }

  @Test
  void un_sixieme_fichier_est_refuse() throws Exception {
    String client = comptes.inscrireEtConnecter("pj.nombre@exemple.fr", "CLIENT");
    String pieces = pieces(client);
    for (int i = 0; i < 5; i++) {
      assertThat(
              requetes
                  .envoyerFichier(pieces, "p" + i + ".png", "image/png", PNG, client)
                  .statusCode())
          .isEqualTo(201);
    }

    assertThat(requetes.envoyerFichier(pieces, "p6.png", "image/png", PNG, client).statusCode())
        .isEqualTo(400);
  }

  @Test
  void un_nom_hostile_est_nettoye_et_le_fichier_reste_sous_une_cle_uuid() throws Exception {
    String client = comptes.inscrireEtConnecter("pj.nom@exemple.fr", "CLIENT");

    HttpResponse<String> reponse =
        requetes.envoyerFichier(
            pieces(client), "../../etc/<script>x.png", "image/png", PNG, client);

    assertThat(reponse.statusCode()).isEqualTo(201);
    assertThat(reponse.body()).contains("\"nomFichier\":\"_script_x.png\"");
    try (Stream<Path> fichiers = Files.list(DOSSIER)) {
      assertThat(fichiers.map(chemin -> chemin.getFileName().toString()))
          .allMatch(
              nom -> nom.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"));
    }
    assertThat(Files.exists(DOSSIER.resolve("../../etc/_script_x.png"))).isFalse();
  }

  @Test
  void un_envoi_mal_forme_est_refuse() throws Exception {
    String client = comptes.inscrireEtConnecter("pj.forme@exemple.fr", "CLIENT");
    String pieces = pieces(client);

    assertThat(requetes.envoyer("POST", pieces, "{}", client).statusCode()).isEqualTo(415);
    assertThat(
            requetes
                .envoyerFichier(pieces, "vide.png", "image/png", new byte[0], client)
                .statusCode())
        .isEqualTo(400);
  }

  @Test
  void hors_brouillon_on_ne_peut_ni_ajouter_ni_supprimer() throws Exception {
    String client = comptes.inscrireEtConnecter("pj.publiee@exemple.fr", "CLIENT");
    String pieces = pieces(client);
    Long pieceId =
        ComptesDeTest.premierId(
            requetes.envoyerFichier(pieces, "a.png", "image/png", PNG, client).body());
    requetes.envoyer("POST", pieces.replace("/pieces-jointes", "/publication"), null, client);

    assertThat(requetes.envoyerFichier(pieces, "b.png", "image/png", PNG, client).statusCode())
        .isEqualTo(400);
    assertThat(requetes.envoyer("DELETE", pieces + "/" + pieceId, null, client).statusCode())
        .isEqualTo(400);
  }

  @Test
  void un_autre_client_recoit_404_sur_chaque_route() throws Exception {
    String victime = comptes.inscrireEtConnecter("pj.victime@exemple.fr", "CLIENT");
    String pieces = pieces(victime);
    Long pieceId =
        ComptesDeTest.premierId(
            requetes.envoyerFichier(pieces, "a.png", "image/png", PNG, victime).body());
    String intrus = comptes.inscrireEtConnecter("pj.intrus@exemple.fr", "CLIENT");

    assertThat(
            List.of(
                requetes.envoyerFichier(pieces, "b.png", "image/png", PNG, intrus).statusCode(),
                requetes.envoyer("GET", pieces, null, intrus).statusCode(),
                requetes.telecharger(pieces + "/" + pieceId + "/contenu", intrus).statusCode(),
                requetes.envoyer("DELETE", pieces + "/" + pieceId, null, intrus).statusCode()))
        .containsOnly(404);
    assertThat(requetes.envoyer("GET", pieces, null, victime).body()).contains("a.png");
  }

  @Test
  void seul_un_artisan_autorise_telecharge() throws Exception {
    String client = comptes.inscrireEtConnecter("pj.artisan.client@exemple.fr", "CLIENT");
    String pieces = pieces(client);
    Long pieceId =
        ComptesDeTest.premierId(
            requetes.envoyerFichier(pieces, "a.png", "image/png", PNG, client).body());
    String chemin = pieces.replace("/api/clients/", "/api/artisans/") + "/" + pieceId + "/contenu";
    String autorise = comptes.creerArtisan("pj.autorise@exemple.fr", specialiteId, true);
    String nonVerifie = comptes.creerArtisan("pj.nonverifie@exemple.fr", specialiteId, false);
    String autreSpecialite =
        comptes.creerArtisan("pj.autre@exemple.fr", comptes.specialiteDUneAutreCategorie(), true);
    String sansProfil = comptes.inscrireEtConnecter("pj.sansprofil@exemple.fr", "ARTISAN");

    assertThat(requetes.telecharger(chemin, autorise).statusCode())
        .as("brouillon : invisible meme pour un artisan autorise")
        .isEqualTo(404);
    requetes.envoyer("POST", pieces.replace("/pieces-jointes", "/publication"), null, client);

    HttpResponse<byte[]> telechargement = requetes.telecharger(chemin, autorise);
    assertThat(telechargement.statusCode()).isEqualTo(200);
    assertThat(telechargement.body()).isEqualTo(PNG);
    for (String jeton : List.of(nonVerifie, autreSpecialite, sansProfil)) {
      assertThat(requetes.telecharger(chemin, jeton).statusCode()).isEqualTo(404);
    }
  }

  @Test
  void les_roles_et_l_authentification_sont_exiges() throws Exception {
    String client = comptes.inscrireEtConnecter("pj.role.client@exemple.fr", "CLIENT");
    String pieces = pieces(client);
    String artisan = comptes.inscrireEtConnecter("pj.role.artisan@exemple.fr", "ARTISAN");
    String admin = comptes.connecterAdministrateur("pj.role.admin@exemple.fr");
    String cheminArtisan = pieces.replace("/api/clients/", "/api/artisans/") + "/1/contenu";

    for (String jeton : List.of(artisan, admin)) {
      assertThat(requetes.envoyerFichier(pieces, "a.png", "image/png", PNG, jeton).statusCode())
          .isEqualTo(403);
      assertThat(requetes.envoyer("GET", pieces, null, jeton).statusCode()).isEqualTo(403);
      assertThat(requetes.envoyer("DELETE", pieces + "/1", null, jeton).statusCode())
          .isEqualTo(403);
    }
    assertThat(requetes.telecharger(cheminArtisan, client).statusCode()).isEqualTo(403);
    assertThat(requetes.telecharger(cheminArtisan, admin).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyerFichier(pieces, "a.png", "image/png", PNG, null).statusCode())
        .isEqualTo(401);
  }

  /** Cree une demande en brouillon pour ce client et rend le chemin de ses pieces jointes. */
  private String pieces(String jeton) throws Exception {
    Long adresseId = comptes.ajouterAdresse(jeton, "1 rue A", "69001", "Lyon");
    String corps =
        """
        {"specialiteId":%d,"adresseId":%d,"titre":"Fuite","description":"L'eau coule",
         "budgetMinCentimes":1000,"budgetMaxCentimes":2000,"urgence":"NORMALE",
         "dateInterventionSouhaitee":"%s"}
        """
            .formatted(specialiteId, adresseId, Instant.now().plus(3, ChronoUnit.DAYS));
    HttpResponse<String> demande =
        requetes.envoyer("POST", "/api/clients/moi/demandes", corps, jeton);
    assertThat(demande.statusCode()).isEqualTo(201);
    return "/api/clients/moi/demandes/"
        + ComptesDeTest.premierId(demande.body())
        + "/pieces-jointes";
  }

  private static Path dossierTemporaire() {
    try {
      return Files.createTempDirectory("bahi27-pieces-jointes");
    } catch (IOException erreur) {
      throw new UncheckedIOException(erreur);
    }
  }
}
