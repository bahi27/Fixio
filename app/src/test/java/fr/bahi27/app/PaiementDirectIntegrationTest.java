package fr.bahi27.app;

import static fr.bahi27.app.support.MissionsDeTest.ARTISAN;
import static fr.bahi27.app.support.MissionsDeTest.CLIENT;
import static fr.bahi27.app.support.MissionsDeTest.dans;
import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.DemandesDeTest;
import fr.bahi27.app.support.MissionsDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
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
 * Lancement reel (paiement en ligne inactif) : le client paie l'artisan directement, la mission va
 * jusqu'a l'avis sans paiement en ligne, chacun declare seulement sa part.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class PaiementDirectIntegrationTest {

  private static final String MOYENS = "/api/artisans/moi/profil/moyens-paiement";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;

  private RequetesHttp requetes;
  private ComptesDeTest comptes;
  private MissionsDeTest missions;
  private String client;
  private String artisan;
  private Long demandeId;

  @BeforeEach
  void preparer() throws Exception {
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    missions = new MissionsDeTest(requetes);
    Long specialiteId = comptes.specialite(0);
    client = comptes.inscrireEtConnecter(email("direct.client"), "CLIENT");
    artisan = comptes.creerArtisan(email("direct.artisan"), specialiteId, true);
    demandeId =
        new DemandesDeTest(requetes, comptes)
            .creerEtPublier(client, specialiteId, "Fuite", "12 rue Directe");
  }

  @Test
  void le_parcours_complet_va_jusqu_a_l_avis_sans_paiement_en_ligne() throws Exception {
    Long missionId = missions.creer(client, artisan, demandeId);
    assertThat(lire(CLIENT, client, missionId))
        .contains("\"moyensPaiement\":[\"VIREMENT\",\"CHEQUE\"]");
    terminer(missionId);

    assertThat(declarer("PUT", CLIENT, client, missionId, "paiement-envoye"))
        .contains("\"paiementEnvoyeLe\":\"", "\"paiementRecuLe\":null", "\"statut\":\"TERMINEE\"");
    assertThat(declarer("PUT", ARTISAN, artisan, missionId, "paiement-recu"))
        .contains("\"paiementRecuLe\":\"");
    assertThat(declarer("DELETE", CLIENT, client, missionId, "paiement-envoye"))
        .contains("\"paiementEnvoyeLe\":null", "\"paiementRecuLe\":\"");
    String avis = CLIENT + "/" + missionId + "/avis";
    assertThat(requetes.envoyer("POST", avis, "{\"note\":5}", client).statusCode()).isEqualTo(201);
  }

  @Test
  void le_client_voit_les_moyens_de_paiement_sur_l_offre_avant_d_accepter() throws Exception {
    proposer(artisan);

    String offres =
        requetes
            .envoyer("GET", DemandesDeTest.DEMANDES + "/" + demandeId + "/offres", null, client)
            .body();

    assertThat(offres).contains("\"moyensPaiement\":[\"VIREMENT\",\"CHEQUE\"]");
  }

  @Test
  void sans_moyen_de_paiement_l_artisan_ne_peut_pas_proposer_d_offre() throws Exception {
    String vide = "{\"moyensPaiement\":[]}";
    assertThat(requetes.envoyer("PUT", MOYENS, vide, artisan).statusCode()).isEqualTo(200);

    assertThat(proposer(artisan)).isEqualTo(400);
  }

  @Test
  void chacun_ne_change_que_sa_declaration_et_seulement_apres_la_fin() throws Exception {
    Long missionId = missions.creer(client, artisan, demandeId);
    assertThat(statut("PUT", CLIENT, client, missionId, "paiement-envoye")).isEqualTo(400);
    terminer(missionId);
    String autreClient = comptes.inscrireEtConnecter(email("direct.autre"), "CLIENT");

    assertThat(statut("PUT", CLIENT, autreClient, missionId, "paiement-envoye")).isEqualTo(404);
    assertThat(statut("PUT", CLIENT, artisan, missionId, "paiement-envoye")).isEqualTo(403);
    assertThat(statut("PUT", ARTISAN, client, missionId, "paiement-recu")).isEqualTo(403);
    assertThat(statut("PUT", CLIENT, null, missionId, "paiement-envoye")).isEqualTo(401);
    assertThat(statut("DELETE", ARTISAN, null, missionId, "paiement-recu")).isEqualTo(401);
  }

  @Test
  void les_moyens_de_paiement_sont_controles() throws Exception {
    String inconnu = "{\"moyensPaiement\":[\"BITCOIN\"]}";
    String valide = "{\"moyensPaiement\":[\"ESPECES\"]}";

    assertThat(requetes.envoyer("PUT", MOYENS, inconnu, artisan).statusCode()).isEqualTo(400);
    assertThat(requetes.envoyer("PUT", MOYENS, "{}", artisan).statusCode()).isEqualTo(400);
    assertThat(requetes.envoyer("PUT", MOYENS, valide, client).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyer("PUT", MOYENS, valide, null).statusCode()).isEqualTo(401);
    assertThat(requetes.envoyer("PUT", MOYENS, valide, artisan).body())
        .contains("\"moyensPaiement\":[\"ESPECES\"]");
  }

  private int proposer(String jeton) throws Exception {
    String corps =
        """
        {"prixProposeCentimes":45000,"description":"Intervention","dureeEstimeeHeures":2.0,
         "dateExpiration":"%s"}
        """
            .formatted(dans(7));
    String chemin = "/api/artisans/moi/demandes/" + demandeId + "/offres";
    return requetes.envoyer("POST", chemin, corps, jeton).statusCode();
  }

  private void terminer(Long missionId) throws Exception {
    assertThat(missions.planifier(artisan, missionId, dans(1)).statusCode()).isEqualTo(200);
    assertThat(missions.agir(ARTISAN, artisan, missionId, "demarrage").statusCode()).isEqualTo(200);
    assertThat(missions.agir(ARTISAN, artisan, missionId, "fin").statusCode()).isEqualTo(200);
  }

  private String lire(String racine, String jeton, Long missionId) throws Exception {
    return requetes.envoyer("GET", racine + "/" + missionId, null, jeton).body();
  }

  private String declarer(
      String methode, String racine, String jeton, Long missionId, String declaration)
      throws Exception {
    var reponse =
        requetes.envoyer(methode, racine + "/" + missionId + "/" + declaration, null, jeton);
    assertThat(reponse.statusCode()).isEqualTo(200);
    return reponse.body();
  }

  private int statut(
      String methode, String racine, String jeton, Long missionId, String declaration)
      throws Exception {
    return requetes
        .envoyer(methode, racine + "/" + missionId + "/" + declaration, null, jeton)
        .statusCode();
  }

  private static String email(String prefixe) {
    return prefixe + System.nanoTime() + "@exemple.fr";
  }
}
