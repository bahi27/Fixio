package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.DemandesDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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

/** Demandes vues par l'artisan, sans profil, et verification qu'aucune donnee du client ne fuit. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class DemandeArtisanIntegrationTest {

  private static final String DEMANDES = "/api/artisans/moi/demandes";
  private static final String NOM = "Zorglubius";
  private static final String PRENOM = "Berenicia";
  private static final String EMAIL = "berenicia.zorglubius@exemple.fr";
  private static final String TELEPHONE = "0699887766";
  private static final String RUE = "17 impasse des Secrets";
  private static final Path DOSSIER = dossierTemporaire();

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
  private DemandesDeTest demandes;
  private Long specialiteId;

  @BeforeEach
  void preparer() throws Exception {
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    demandes = new DemandesDeTest(requetes, comptes);
    specialiteId = comptes.specialite(0);
  }

  @Test
  void un_artisan_verifie_voit_les_demandes_publiees_sans_aucune_donnee_du_client()
      throws Exception {
    String client = clientIdentifiable("fuite.client@exemple.fr");
    Long publiee = demandes.creer(client, specialiteId, "Fuite visible", RUE);
    demandes.ajouterPhoto(client, publiee, "evier.png");
    demandes.publier(client, publiee);
    demandes.creer(client, specialiteId, "Brouillon cache", RUE);
    demandes.creerEtPublier(
        client, comptes.specialiteDUneAutreCategorie(), "Autre specialite", RUE);
    String artisan = comptes.creerArtisan("fuite.artisan@exemple.fr", specialiteId, true);

    HttpResponse<String> liste = requetes.envoyer("GET", DEMANDES, null, artisan);
    HttpResponse<String> detail = requetes.envoyer("GET", DEMANDES + "/" + publiee, null, artisan);

    assertThat(liste.statusCode()).isEqualTo(200);
    assertThat(liste.body())
        .contains("Fuite visible", "\"ville\":\"Marseille\"", "\"codePostal\":\"13008\"")
        .contains("\"taille\":20")
        .doesNotContain("Brouillon cache", "Autre specialite");
    assertThat(detail.statusCode()).isEqualTo(200);
    assertThat(detail.body()).contains("Fuite visible", "evier.png");
    for (String corps : List.of(liste.body(), detail.body())) {
      assertThat(corps)
          .doesNotContain(NOM, PRENOM, EMAIL, "zorglubius", TELEPHONE, RUE, "impasse")
          .doesNotContain("clientId", "adresseId", "cleStockage", "\"rue\"", "\"email\"");
    }
  }

  @Test
  void un_artisan_non_verifie_ou_sans_profil_recoit_403_sur_la_liste() throws Exception {
    String nonVerifie = comptes.creerArtisan("nv.artisan@exemple.fr", specialiteId, false);
    String sansProfil = comptes.inscrireEtConnecter("sp.artisan@exemple.fr", "ARTISAN");

    for (String jeton : List.of(nonVerifie, sansProfil)) {
      HttpResponse<String> reponse = requetes.envoyer("GET", DEMANDES, null, jeton);
      assertThat(reponse.statusCode()).isEqualTo(403);
      assertThat(reponse.body()).contains("Profil artisan non verifie");
    }
  }

  @Test
  void une_demande_hors_de_portee_repond_404() throws Exception {
    String client = clientIdentifiable("portee.client@exemple.fr");
    Long brouillon = demandes.creer(client, specialiteId, "Brouillon", RUE);
    Long autre =
        demandes.creerEtPublier(client, comptes.specialiteDUneAutreCategorie(), "Autre", RUE);
    Long publiee = demandes.creerEtPublier(client, specialiteId, "Publiee", RUE);
    String artisan = comptes.creerArtisan("portee.artisan@exemple.fr", specialiteId, true);
    String nonVerifie = comptes.creerArtisan("portee.nv@exemple.fr", specialiteId, false);

    for (Long id : List.of(brouillon, autre, 999_999L)) {
      HttpResponse<String> reponse = requetes.envoyer("GET", DEMANDES + "/" + id, null, artisan);
      assertThat(reponse.statusCode()).isEqualTo(404);
      assertThat(reponse.body()).doesNotContain(NOM, RUE, "Brouillon", "Autre");
    }
    assertThat(requetes.envoyer("GET", DEMANDES + "/" + publiee, null, nonVerifie).statusCode())
        .isEqualTo(404);
  }

  @Test
  void la_pagination_est_bornee() throws Exception {
    String artisan = comptes.creerArtisan("page.artisan@exemple.fr", specialiteId, true);

    assertThat(requetes.envoyer("GET", DEMANDES + "?taille=50", null, artisan).statusCode())
        .isEqualTo(200);
    assertThat(requetes.envoyer("GET", DEMANDES + "?taille=51", null, artisan).statusCode())
        .isEqualTo(400);
  }

  @Test
  void un_client_ou_un_administrateur_recoit_403_et_sans_jeton_401() throws Exception {
    String client = comptes.inscrireEtConnecter("role.client.da@exemple.fr", "CLIENT");
    String admin = comptes.connecterAdministrateur("role.admin.da@exemple.fr");

    for (String jeton : List.of(client, admin)) {
      assertThat(requetes.envoyer("GET", DEMANDES, null, jeton).statusCode()).isEqualTo(403);
      assertThat(requetes.envoyer("GET", DEMANDES + "/1", null, jeton).statusCode()).isEqualTo(403);
    }
    assertThat(requetes.envoyer("GET", DEMANDES, null, null).statusCode()).isEqualTo(401);
    assertThat(requetes.envoyer("GET", DEMANDES + "/1", null, null).statusCode()).isEqualTo(401);
  }

  private String clientIdentifiable(String prefixe) throws Exception {
    return comptes.inscrireEtConnecter(
        prefixe.replace("@exemple.fr", "") + "." + EMAIL, "CLIENT", NOM, PRENOM, TELEPHONE);
  }

  private static Path dossierTemporaire() {
    try {
      return Files.createTempDirectory("bahi27-demandes-artisan");
    } catch (IOException erreur) {
      throw new UncheckedIOException(erreur);
    }
  }
}
