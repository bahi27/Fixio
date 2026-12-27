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

/** Le metier Autre : une precision obligatoire, visible de tout artisan verifie et de l'admin. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class MetierAutreIntegrationTest {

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
  void une_demande_autre_sans_precision_ou_avec_un_telephone_est_refusee() throws Exception {
    String client = comptes.inscrireEtConnecter("autre.refus@exemple.fr", "CLIENT");
    Long adresse = comptes.ajouterAdresse(client, "1 rue A", "13008", "Marseille");

    for (String precision : new String[] {"null", "\"  \"", "\"Appelez le 0612345678\""}) {
      HttpResponse<String> reponse = creer(client, adresse, precision);
      assertThat(reponse.statusCode()).isEqualTo(400);
    }
  }

  @Test
  void la_precision_est_vue_par_tout_artisan_verifie_et_par_l_administrateur() throws Exception {
    String client = comptes.inscrireEtConnecter("autre.client@exemple.fr", "CLIENT");
    Long adresse = comptes.ajouterAdresse(client, "1 rue A", "13008", "Marseille");
    HttpResponse<String> creee = creer(client, adresse, "\"Poser une etagere\"");
    Long demande = ComptesDeTest.premierId(creee.body());
    demandes.publier(client, demande);
    String artisan = comptes.creerArtisan("autre.artisan@exemple.fr", comptes.specialite(0), true);
    String admin = comptes.connecterAdministrateur("autre.admin@exemple.fr");

    assertThat(creee.statusCode()).isEqualTo(201);
    assertThat(requetes.envoyer("GET", "/api/artisans/moi/demandes", null, artisan).body())
        .contains("\"precisionMetier\":\"Poser une etagere\"");
    assertThat(requetes.envoyer("GET", "/api/admin/demandes", null, admin).body())
        .contains("\"precisionMetier\":\"Poser une etagere\"");
  }

  @Test
  void un_artisan_qui_choisit_autre_doit_preciser_son_metier() throws Exception {
    String artisan = comptes.creerArtisan("autre.metier@exemple.fr", comptes.specialite(0), true);
    String sans = metierAutre(null);
    String avec = metierAutre("\"Vitrier\"");

    assertThat(specialites(artisan, sans).statusCode()).isEqualTo(400);
    HttpResponse<String> reponse = specialites(artisan, avec);
    assertThat(reponse.statusCode()).isEqualTo(200);
    assertThat(reponse.body()).contains("\"precisionMetier\":\"Vitrier\"");
  }

  private HttpResponse<String> creer(String client, Long adresse, String precision)
      throws Exception {
    String corps =
        """
        {"specialiteId":%d,"adresseId":%d,"titre":"Petit travail","description":"Details",
         "budgetMinCentimes":10000,"budgetMaxCentimes":30000,"urgence":"NORMALE",
         "dateInterventionSouhaitee":"%s","precisionMetier":%s}
        """
            .formatted(
                comptes.metierAutre(),
                adresse,
                Instant.now().plus(5, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS),
                precision);
    return requetes.envoyer("POST", DemandesDeTest.DEMANDES, corps, client);
  }

  private String metierAutre(String precision) throws Exception {
    return """
        {"specialites":[{"specialiteId":%d,"tarifHoraireIndicatifCentimes":4500,
         "anneesExperience":3,"precisionMetier":%s}]}
        """
        .formatted(comptes.metierAutre(), precision);
  }

  private HttpResponse<String> specialites(String artisan, String corps) throws Exception {
    return requetes.envoyer("PUT", "/api/artisans/moi/profil/specialites", corps, artisan);
  }
}
