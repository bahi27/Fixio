package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.DemandesDeTest;
import fr.bahi27.app.support.MissionsDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Accueil du client et de l'artisan, par HTTP et sans profil : un seul appel par ecran. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class AccueilIntegrationTest {

  private static final String ACCUEIL_CLIENT = "/api/clients/moi/accueil";
  private static final String ACCUEIL_ARTISAN = "/api/artisans/moi/accueil";
  private static final Pattern AUTEURS =
      Pattern.compile("\"artisansEnAttente\":\\[(\\{[^\\]]*\\})\\]");

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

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
  void le_client_voit_ses_offres_en_attente_sans_rien_de_l_identite_legale_de_l_artisan()
      throws Exception {
    String client = comptes.inscrireEtConnecter("acl.client@exemple.fr", "CLIENT");
    Long demandeId = demandes.creerEtPublier(client, specialiteId, "Fuite", "3 rue Cachee");
    String artisan =
        comptes.creerArtisan(
            "acl.artisan@exemple.fr", specialiteId, true, "Legalissime", "Hortense", "0644332211");
    proposer(artisan, demandeId);

    HttpResponse<String> reponse = requetes.envoyer("GET", ACCUEIL_CLIENT, null, client);

    assertThat(reponse.statusCode()).isEqualTo(200);
    assertThat(reponse.body())
        .contains("\"titre\":\"Fuite\"", "\"offresEnAttente\":1", "\"prixMinCentimes\":45000")
        .contains("\"prochainRendezVous\":null")
        .doesNotContain("Legalissime", "Hortense", "0644332211", "acl.artisan", "3 rue Cachee")
        .doesNotContainIgnoringCase("siret")
        .doesNotContainPattern("\\d{14}");
    Matcher auteurs = AUTEURS.matcher(reponse.body());
    assertThat(auteurs.find()).isTrue();
    assertThat(auteurs.group(1)).isEqualTo("{\"nomAffichage\":\"Artisan Test\",\"photo\":null}");
  }

  @Test
  void l_artisan_retenu_voit_son_rendez_vous_avec_le_titre_et_la_ville_seulement()
      throws Exception {
    String client =
        comptes.inscrireEtConnecter(
            "acl.rdv.client@exemple.fr", "CLIENT", "Secretnom", "Prenomcache", "0655443322");
    Long demandeId = demandes.creerEtPublier(client, specialiteId, "Serrure", "9 rue Privee");
    String artisan = comptes.creerArtisan("acl.rdv.artisan@exemple.fr", specialiteId, true);
    MissionsDeTest missions = new MissionsDeTest(requetes);
    Long missionId = missions.creer(client, artisan, demandeId);
    missions.planifier(artisan, missionId, MissionsDeTest.dans(3));

    HttpResponse<String> vueArtisan = requetes.envoyer("GET", ACCUEIL_ARTISAN, null, artisan);
    HttpResponse<String> vueClient = requetes.envoyer("GET", ACCUEIL_CLIENT, null, client);

    assertThat(vueArtisan.statusCode()).isEqualTo(200);
    assertThat(vueArtisan.body())
        .contains("\"missionId\":" + missionId, "\"titreDemande\":\"Serrure\"", "\"ville\":")
        .contains("\"profilVerifie\":true")
        .doesNotContain("9 rue Privee", "Prenomcache", "Secretnom", "0655443322", "acl.rdv.client");
    assertThat(vueClient.body())
        .contains("\"prochainRendezVous\":{\"missionId\":" + missionId)
        .contains("\"artisanNomAffichage\":\"Artisan Test\"");
  }

  @Test
  void un_autre_client_ne_voit_rien_et_un_artisan_non_verifie_ne_recoit_aucune_demande()
      throws Exception {
    String client = comptes.inscrireEtConnecter("acl.seul@exemple.fr", "CLIENT");
    demandes.creerEtPublier(client, specialiteId, "Peinture", "1 rue A");
    String intrus = comptes.inscrireEtConnecter("acl.intrus@exemple.fr", "CLIENT");
    String nonVerifie = comptes.creerArtisan("acl.nonverifie@exemple.fr", specialiteId, false);

    assertThat(requetes.envoyer("GET", ACCUEIL_CLIENT, null, intrus).body())
        .isEqualTo("{\"demandes\":[],\"prochainRendezVous\":null}");
    assertThat(requetes.envoyer("GET", ACCUEIL_ARTISAN, null, nonVerifie).body())
        .isEqualTo(
            "{\"rendezVous\":[],\"nouvellesDemandes\":[],\"profilVerifie\":false,\"aUnMetier\":true}");
  }

  @Test
  void chaque_accueil_exige_son_role_et_un_jeton() throws Exception {
    String client = comptes.inscrireEtConnecter("acl.role.client@exemple.fr", "CLIENT");
    String artisan = comptes.inscrireEtConnecter("acl.role.artisan@exemple.fr", "ARTISAN");
    String admin = comptes.connecterAdministrateur("acl.role.admin@exemple.fr");

    assertThat(requetes.envoyer("GET", ACCUEIL_CLIENT, null, artisan).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyer("GET", ACCUEIL_CLIENT, null, admin).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyer("GET", ACCUEIL_ARTISAN, null, client).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyer("GET", ACCUEIL_ARTISAN, null, null).statusCode()).isEqualTo(401);
    assertThat(requetes.envoyer("GET", ACCUEIL_CLIENT, null, null).statusCode()).isEqualTo(401);
  }

  private void proposer(String jetonArtisan, Long demandeId) throws Exception {
    String corps =
        """
        {"prixProposeCentimes":45000,"description":"Intervention","dureeEstimeeHeures":2.0,
         "dateExpiration":"%s"}
        """
            .formatted(MissionsDeTest.dans(7));
    HttpResponse<String> reponse =
        requetes.envoyer(
            "POST", "/api/artisans/moi/demandes/" + demandeId + "/offres", corps, jetonArtisan);
    assertThat(reponse.statusCode()).isEqualTo(201);
  }
}
