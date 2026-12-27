package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.DemandesDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Un artisan voit toutes les demandes de la categorie de ses metiers : liste, detail et offre. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class MetiersGenerauxIntegrationTest {

  private static final String DEMANDES = "/api/artisans/moi/demandes";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;

  private RequetesHttp requetes;
  private ComptesDeTest comptes;
  private DemandesDeTest demandes;

  @BeforeEach
  void preparer() {
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    demandes = new DemandesDeTest(requetes, comptes);
  }

  @Test
  void un_artisan_en_plomberie_voit_une_ancienne_demande_de_fuite_et_peut_y_repondre()
      throws Exception {
    Long fuite = comptes.specialite(0);
    String client = comptes.inscrireEtConnecter("general.client@exemple.fr", "CLIENT");
    Long demande = demandes.creerEtPublier(client, fuite, "Fuite sous evier", "1 rue A");
    demandes.creerEtPublier(
        client, comptes.specialiteDUneAutreCategorie(), "Panne de courant", "1 rue A");
    String artisan =
        comptes.creerArtisan("general.artisan@exemple.fr", comptes.metierGeneralDe(fuite), true);

    HttpResponse<String> liste = requetes.envoyer("GET", DEMANDES, null, artisan);
    HttpResponse<String> detail = requetes.envoyer("GET", DEMANDES + "/" + demande, null, artisan);

    assertThat(liste.body()).contains("Fuite sous evier").doesNotContain("Panne de courant");
    assertThat(detail.statusCode()).isEqualTo(200);
    assertThat(proposer(artisan, demande).statusCode()).isEqualTo(201);
  }

  @Test
  void un_artisan_d_un_ancien_metier_precis_voit_les_demandes_du_metier_general() throws Exception {
    Long fuite = comptes.specialite(0);
    String client = comptes.inscrireEtConnecter("precis.client@exemple.fr", "CLIENT");
    Long demande =
        demandes.creerEtPublier(client, comptes.metierGeneralDe(fuite), "Robinet", "1 rue A");
    String artisan = comptes.creerArtisan("precis.artisan@exemple.fr", fuite, true);

    assertThat(requetes.envoyer("GET", DEMANDES, null, artisan).body()).contains("Robinet");
    assertThat(proposer(artisan, demande).statusCode()).isEqualTo(201);
  }

  @Test
  void une_demande_d_une_autre_categorie_reste_introuvable() throws Exception {
    String client = comptes.inscrireEtConnecter("autre.client@exemple.fr", "CLIENT");
    Long demande =
        demandes.creerEtPublier(
            client, comptes.specialiteDUneAutreCategorie(), "Disjoncteur", "1 rue A");
    String artisan =
        comptes.creerArtisan(
            "autre.artisan@exemple.fr", comptes.metierGeneralDe(comptes.specialite(0)), true);

    assertThat(requetes.envoyer("GET", DEMANDES + "/" + demande, null, artisan).statusCode())
        .isEqualTo(404);
    assertThat(proposer(artisan, demande).statusCode()).isEqualTo(404);
  }

  private HttpResponse<String> proposer(String jeton, Long demandeId) throws Exception {
    String corps =
        """
        {"prixProposeCentimes":12000,"description":"Intervention","dureeEstimeeHeures":2,
         "dateExpiration":"%s"}
        """
            .formatted(Instant.now().plus(7, ChronoUnit.DAYS));
    return requetes.envoyer("POST", DEMANDES + "/" + demandeId + "/offres", corps, jeton);
  }
}
