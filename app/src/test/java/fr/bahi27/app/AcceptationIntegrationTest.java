package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.DemandesDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpResponse;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Acceptation d'une offre et annulation d'une demande publiee, par HTTP et sans profil. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class AcceptationIntegrationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;
  @Autowired private JdbcTemplate jdbcTemplate;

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
  void accepter_une_offre_attribue_la_demande_et_refuse_l_autre() throws Exception {
    String client = comptes.inscrireEtConnecter("acc.client@exemple.fr", "CLIENT");
    Long demandeId = demandes.creerEtPublier(client, specialiteId, "Fuite", "1 rue A");
    String retenu =
        comptes.creerArtisan(
            "acc.retenu@exemple.fr", specialiteId, true, "Legalissime", "Hortense", "0644332211");
    String ecarte = comptes.creerArtisan("acc.ecarte@exemple.fr", specialiteId, true);
    Long offreRetenue = proposer(retenu, demandeId, 45_000);
    Long offreEcartee = proposer(ecarte, demandeId, 50_000);

    HttpResponse<String> acceptation = accepter(client, demandeId, offreRetenue);

    assertThat(acceptation.statusCode()).isEqualTo(200);
    assertThat(acceptation.body())
        .contains("\"statutOffre\":\"ACCEPTEE\"", "\"statutDemande\":\"ATTRIBUEE\"")
        .contains("\"missionId\":", "\"statutMission\":\"PLANIFIEE\"")
        .doesNotContain("Legalissime", "Hortense", "0644332211", "acc.retenu")
        .doesNotContainIgnoringCase("siret")
        .doesNotContainPattern("\\d{14}");
    assertThat(statutOffre(offreRetenue)).isEqualTo("ACCEPTEE");
    assertThat(statutOffre(offreEcartee)).isEqualTo("REFUSEE");
    assertThat(statutDemande(demandeId)).isEqualTo("ATTRIBUEE");
    assertThat(accepter(client, demandeId, offreEcartee).statusCode()).isEqualTo(400);
    assertThat(annuler(client, demandeId).statusCode()).isEqualTo(400);
    String detail = "/api/artisans/moi/demandes/" + demandeId;
    assertThat(requetes.envoyer("GET", detail, null, retenu).statusCode()).isEqualTo(200);
    assertThat(requetes.envoyer("GET", detail, null, ecarte).statusCode()).isEqualTo(404);
  }

  @Test
  void annuler_une_demande_publiee_refuse_ses_offres_en_attente() throws Exception {
    String client = comptes.inscrireEtConnecter("ann.client@exemple.fr", "CLIENT");
    Long demandeId = demandes.creerEtPublier(client, specialiteId, "Fuite", "1 rue A");
    String premier = comptes.creerArtisan("ann.premier@exemple.fr", specialiteId, true);
    String second = comptes.creerArtisan("ann.second@exemple.fr", specialiteId, true);
    Long enAttente = proposer(premier, demandeId, 1_000);
    Long retiree = proposer(second, demandeId, 2_000);
    requetes.envoyer("POST", "/api/artisans/moi/offres/" + retiree + "/retrait", null, second);

    HttpResponse<String> annulation = annuler(client, demandeId);

    assertThat(annulation.statusCode()).isEqualTo(200);
    assertThat(annulation.body()).contains("\"statut\":\"ANNULEE\"");
    assertThat(statutOffre(enAttente)).isEqualTo("REFUSEE");
    assertThat(statutOffre(retiree)).isEqualTo("RETIREE");
    assertThat(accepter(client, demandeId, enAttente).statusCode()).isEqualTo(400);
  }

  @Test
  void une_offre_expiree_ne_s_accepte_pas() throws Exception {
    String client = comptes.inscrireEtConnecter("exp.client@exemple.fr", "CLIENT");
    Long demandeId = demandes.creerEtPublier(client, specialiteId, "Fuite", "1 rue A");
    Long offreId =
        proposer(comptes.creerArtisan("exp.artisan@exemple.fr", specialiteId, true), demandeId, 1);
    // Simule le temps qui passe : la tache planifiee n'est pas encore passee sur cette offre.
    jdbcTemplate.update(
        "UPDATE offre SET date_expiration = ? WHERE id = ?",
        Timestamp.from(Instant.now().minusSeconds(60)),
        offreId);

    HttpResponse<String> reponse = accepter(client, demandeId, offreId);

    assertThat(reponse.statusCode()).isEqualTo(400);
    assertThat(reponse.body()).contains("Cette offre a expire");
    assertThat(statutOffre(offreId)).isEqualTo("EN_ATTENTE");
    assertThat(statutDemande(demandeId)).isEqualTo("PUBLIEE");
  }

  @Test
  void deux_acceptations_simultanees_une_seule_reussit() throws Exception {
    String client = comptes.inscrireEtConnecter("conc.client@exemple.fr", "CLIENT");
    Long demandeId = demandes.creerEtPublier(client, specialiteId, "Fuite", "1 rue A");
    Long premiere =
        proposer(comptes.creerArtisan("conc.a@exemple.fr", specialiteId, true), demandeId, 1_000);
    Long seconde =
        proposer(comptes.creerArtisan("conc.b@exemple.fr", specialiteId, true), demandeId, 2_000);

    List<Integer> statuts = accepterEnMemeTemps(client, demandeId, List.of(premiere, seconde));

    assertThat(statuts).containsOnlyOnce(200);
    assertThat(statuts)
        .filteredOn(statut -> statut != 200)
        .allMatch(statut -> statut == 409 || statut == 400);
    Integer acceptees =
        jdbcTemplate.queryForObject(
            "SELECT count(*) FROM offre WHERE demande_id = ? AND statut = 'ACCEPTEE'",
            Integer.class,
            demandeId);
    assertThat(acceptees).isEqualTo(1);
    assertThat(List.of(statutOffre(premiere), statutOffre(seconde)))
        .containsExactlyInAnyOrder("ACCEPTEE", "REFUSEE");
    assertThat(statutDemande(demandeId)).isEqualTo("ATTRIBUEE");
    assertThat(nombreDeMissions(demandeId)).isEqualTo(1);
  }

  /** Une mission deja presente en base fait echouer la creation apres l'acceptation. */
  @Test
  void si_la_mission_ne_peut_pas_etre_creee_rien_n_est_accepte() throws Exception {
    String client = comptes.inscrireEtConnecter("rb.client@exemple.fr", "CLIENT");
    Long demandeId = demandes.creerEtPublier(client, specialiteId, "Fuite", "1 rue A");
    Long offreId =
        proposer(comptes.creerArtisan("rb.a@exemple.fr", specialiteId, true), demandeId, 1_000);
    Long autre =
        proposer(comptes.creerArtisan("rb.b@exemple.fr", specialiteId, true), demandeId, 2_000);
    jdbcTemplate.update(
        "INSERT INTO mission (offre_id, prix_final_centimes, rue, code_postal, ville, pays, statut,"
            + " version, cree_le, modifie_le)"
            + " VALUES (?, 1, 'r', 'c', 'v', 'p', 'PLANIFIEE', 0, now(), now())",
        offreId);

    HttpResponse<String> reponse = accepter(client, demandeId, offreId);

    assertThat(reponse.statusCode()).isEqualTo(400);
    assertThat(reponse.body()).contains("Une mission existe deja pour cette offre");
    assertThat(statutOffre(offreId)).isEqualTo("EN_ATTENTE");
    assertThat(statutOffre(autre)).isEqualTo("EN_ATTENTE");
    assertThat(statutDemande(demandeId)).isEqualTo("PUBLIEE");
  }

  @Test
  void une_adresse_supprimee_apres_la_publication_est_copiee_dans_la_mission() throws Exception {
    String client = comptes.inscrireEtConnecter("adr.client@exemple.fr", "CLIENT");
    Long demandeId = demandes.creerEtPublier(client, specialiteId, "Fuite", "7 impasse Oubliee");
    Long offreId =
        proposer(comptes.creerArtisan("adr.a@exemple.fr", specialiteId, true), demandeId, 1_000);
    Long adresseId =
        jdbcTemplate.queryForObject(
            "SELECT adresse_id FROM demande WHERE id = ?", Long.class, demandeId);
    assertThat(
            requetes
                .envoyer("DELETE", "/api/utilisateurs/moi/adresses/" + adresseId, null, client)
                .statusCode())
        .isEqualTo(204);

    assertThat(accepter(client, demandeId, offreId).statusCode()).isEqualTo(200);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT rue FROM mission WHERE offre_id = ?", String.class, offreId))
        .isEqualTo("7 impasse Oubliee");
  }

  @Test
  void l_offre_ou_la_demande_d_autrui_repondent_404() throws Exception {
    String client = comptes.inscrireEtConnecter("aut.client@exemple.fr", "CLIENT");
    Long demandeId = demandes.creerEtPublier(client, specialiteId, "Fuite", "1 rue A");
    Long autreDemande = demandes.creerEtPublier(client, specialiteId, "Autre", "1 rue A");
    Long offreId =
        proposer(comptes.creerArtisan("aut.artisan@exemple.fr", specialiteId, true), demandeId, 1);
    String intrus = comptes.inscrireEtConnecter("aut.intrus@exemple.fr", "CLIENT");

    assertThat(accepter(intrus, demandeId, offreId).statusCode()).isEqualTo(404);
    assertThat(accepter(client, autreDemande, offreId).statusCode()).isEqualTo(404);
    assertThat(accepter(client, demandeId, 999_999L).statusCode()).isEqualTo(404);
    assertThat(statutOffre(offreId)).isEqualTo("EN_ATTENTE");
  }

  @Test
  void un_artisan_ou_un_administrateur_recoit_403_et_sans_jeton_401() throws Exception {
    String artisan = comptes.inscrireEtConnecter("acc.role.artisan@exemple.fr", "ARTISAN");
    String admin = comptes.connecterAdministrateur("acc.role.admin@exemple.fr");

    assertThat(accepter(artisan, 1L, 1L).statusCode()).isEqualTo(403);
    assertThat(accepter(admin, 1L, 1L).statusCode()).isEqualTo(403);
    assertThat(accepter(null, 1L, 1L).statusCode()).isEqualTo(401);
  }

  private List<Integer> accepterEnMemeTemps(String client, Long demandeId, List<Long> offres)
      throws Exception {
    CountDownLatch depart = new CountDownLatch(1);
    ExecutorService executeur = Executors.newFixedThreadPool(offres.size());
    try {
      List<Future<Integer>> reponses = new ArrayList<>();
      for (Long offreId : offres) {
        Callable<Integer> acceptation =
            () -> {
              depart.await();
              return accepter(client, demandeId, offreId).statusCode();
            };
        reponses.add(executeur.submit(acceptation));
      }
      depart.countDown();
      List<Integer> statuts = new ArrayList<>();
      for (Future<Integer> reponse : reponses) {
        statuts.add(reponse.get());
      }
      return statuts;
    } finally {
      executeur.shutdown();
    }
  }

  private HttpResponse<String> accepter(String jeton, Long demandeId, Long offreId)
      throws Exception {
    return requetes.envoyer(
        "POST",
        DemandesDeTest.DEMANDES + "/" + demandeId + "/offres/" + offreId + "/acceptation",
        null,
        jeton);
  }

  private HttpResponse<String> annuler(String jeton, Long demandeId) throws Exception {
    return requetes.envoyer(
        "POST", DemandesDeTest.DEMANDES + "/" + demandeId + "/annulation", null, jeton);
  }

  private Long proposer(String jetonArtisan, Long demandeId, long prix) throws Exception {
    String corps =
        """
        {"prixProposeCentimes":%d,"description":"Intervention","dureeEstimeeHeures":2.0,
         "dateExpiration":"%s"}
        """
            .formatted(
                prix, Instant.now().plus(7, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS));
    HttpResponse<String> reponse =
        requetes.envoyer(
            "POST", "/api/artisans/moi/demandes/" + demandeId + "/offres", corps, jetonArtisan);
    assertThat(reponse.statusCode()).isEqualTo(201);
    return ComptesDeTest.premierId(reponse.body());
  }

  private Integer nombreDeMissions(Long demandeId) {
    return jdbcTemplate.queryForObject(
        "SELECT count(*) FROM mission m JOIN offre o ON o.id = m.offre_id WHERE o.demande_id = ?",
        Integer.class,
        demandeId);
  }

  private String statutOffre(Long offreId) {
    return jdbcTemplate.queryForObject(
        "SELECT statut FROM offre WHERE id = ?", String.class, offreId);
  }

  private String statutDemande(Long demandeId) {
    return jdbcTemplate.queryForObject(
        "SELECT statut FROM demande WHERE id = ?", String.class, demandeId);
  }
}
