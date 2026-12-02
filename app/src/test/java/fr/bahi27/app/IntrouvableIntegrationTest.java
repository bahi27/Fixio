package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Regle commune de user et catalog : ressource designee dans l'adresse et absente = 404, reference
 * invalide dans le corps de la requete = 400.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class IntrouvableIntegrationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;

  private RequetesHttp requetes;
  private ComptesDeTest comptes;

  @BeforeEach
  void preparer() {
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
  }

  @Test
  void une_adresse_inconnue_dans_l_adresse_repond_404() throws Exception {
    String client = comptes.inscrireEtConnecter("introuvable.adresse@exemple.fr", "CLIENT");

    assertThat(statut("PUT", "/api/utilisateurs/moi/adresses/999999/defaut", null, client))
        .isEqualTo(404);
    assertThat(statut("DELETE", "/api/utilisateurs/moi/adresses/999999", null, client))
        .isEqualTo(404);
  }

  @Test
  void un_profil_artisan_absent_repond_404() throws Exception {
    String artisan = comptes.inscrireEtConnecter("introuvable.profil@exemple.fr", "ARTISAN");
    String admin = comptes.connecterAdministrateur("introuvable.admin.profil@exemple.fr");

    assertThat(statut("GET", "/api/artisans/moi/profil", null, artisan)).isEqualTo(404);
    assertThat(
            statut(
                "PUT",
                "/api/artisans/moi/profil/siret",
                "{\"numeroSiret\":\"10000000000008\"}",
                artisan))
        .isEqualTo(404);
    assertThat(
            statut(
                "PUT",
                "/api/admin/artisans/999999/verification",
                "{\"statut\":\"VERIFIE\"}",
                admin))
        .isEqualTo(404);
  }

  @Test
  void une_categorie_ou_une_specialite_inconnue_dans_l_adresse_repond_404() throws Exception {
    String admin = comptes.connecterAdministrateur("introuvable.admin.catalogue@exemple.fr");

    assertThat(statut("PUT", "/api/admin/categories/999999", "{\"nom\":\"Inconnue\"}", admin))
        .isEqualTo(404);
    assertThat(statut("PUT", "/api/admin/specialites/999999", "{\"nom\":\"Inconnue\"}", admin))
        .isEqualTo(404);
  }

  @Test
  void une_reference_inconnue_dans_le_corps_repond_400() throws Exception {
    String admin = comptes.connecterAdministrateur("introuvable.admin.corps@exemple.fr");

    HttpResponse<String> specialite =
        requetes.envoyer(
            "POST",
            "/api/admin/specialites",
            "{\"categorieId\":999999,\"nom\":\"Orpheline\"}",
            admin);

    assertThat(specialite.statusCode()).isEqualTo(400);
    assertThat(specialite.body()).contains("Categorie introuvable");
  }

  private int statut(String methode, String chemin, String corps, String jeton) throws Exception {
    return requetes.envoyer(methode, chemin, corps, jeton).statusCode();
  }
}
