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

/** Offres recues par le client, sans profil, et non-fuite de l'identite legale des artisans. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class OffreClientIntegrationTest {

  private static final String NOM_LEGAL = "Vercingetorixia";
  private static final String PRENOM_LEGAL = "Amandine";
  private static final String TELEPHONE_ARTISAN = "0655443322";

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
  void le_client_voit_les_offres_avec_les_seuls_champs_publics_de_l_artisan() throws Exception {
    String client = comptes.inscrireEtConnecter("recues.client@exemple.fr", "CLIENT");
    Long demandeId = demandes.creerEtPublier(client, specialiteId, "Fuite", "1 rue A");
    String emailArtisan = "recues.artisan@exemple.fr";
    String artisan =
        comptes.creerArtisan(
            emailArtisan, specialiteId, true, NOM_LEGAL, PRENOM_LEGAL, TELEPHONE_ARTISAN);
    proposer(artisan, demandeId, 45_000);

    HttpResponse<String> reponse = lister(client, demandeId, "");

    assertThat(reponse.statusCode()).isEqualTo(200);
    assertThat(reponse.body())
        .contains("\"prixProposeCentimes\":45000", "\"nomAffichage\":\"Artisan Test\"")
        .contains("\"tarifHoraireIndicatifCentimes\":4500", "\"villeIntervention\":\"Lyon\"")
        .contains("\"noteMoyenne\"", "\"taille\":20", "\"total\":1");
    assertThat(reponse.body())
        .doesNotContain(NOM_LEGAL, PRENOM_LEGAL, TELEPHONE_ARTISAN, emailArtisan)
        .doesNotContainIgnoringCase("siret")
        .doesNotContain("\"email\"", "\"telephone\"", "\"nom\"", "utilisateurId")
        .doesNotContainPattern("\\d{14}");
  }

  @Test
  void le_detail_d_une_offre_montre_les_memes_champs_publics_que_la_liste() throws Exception {
    String client = comptes.inscrireEtConnecter("detail.client@exemple.fr", "CLIENT");
    Long demandeId = demandes.creerEtPublier(client, specialiteId, "Fuite", "1 rue A");
    Long autreDemande = demandes.creerEtPublier(client, specialiteId, "Evier", "1 rue A");
    proposer(
        comptes.creerArtisan(
            "detail.artisan@exemple.fr",
            specialiteId,
            true,
            NOM_LEGAL,
            PRENOM_LEGAL,
            TELEPHONE_ARTISAN),
        demandeId,
        45_000);
    String liste = lister(client, demandeId, "").body();
    Long offreId = ComptesDeTest.premierId(liste);
    String intrus = comptes.inscrireEtConnecter("detail.intrus@exemple.fr", "CLIENT");

    HttpResponse<String> detail = lister(client, demandeId, "/" + offreId);

    assertThat(detail.statusCode()).isEqualTo(200);
    assertThat(liste).contains(detail.body());
    assertThat(detail.body())
        .doesNotContain(NOM_LEGAL, PRENOM_LEGAL, TELEPHONE_ARTISAN, "\"email\"")
        .doesNotContainPattern("\\d{14}");
    assertThat(lister(client, autreDemande, "/" + offreId).statusCode()).isEqualTo(404);
    assertThat(lister(client, demandeId, "/999999").statusCode()).isEqualTo(404);
    HttpResponse<String> refus = lister(intrus, demandeId, "/" + offreId);
    assertThat(refus.statusCode()).isEqualTo(404);
    assertThat(refus.body()).doesNotContain("45000");
  }

  @Test
  void la_liste_est_paginee_et_bornee() throws Exception {
    String client = comptes.inscrireEtConnecter("recues.page@exemple.fr", "CLIENT");
    Long demandeId = demandes.creerEtPublier(client, specialiteId, "Fuite", "1 rue A");
    proposer(comptes.creerArtisan("recues.p1@exemple.fr", specialiteId, true), demandeId, 1_000);
    proposer(comptes.creerArtisan("recues.p2@exemple.fr", specialiteId, true), demandeId, 2_000);

    HttpResponse<String> page = lister(client, demandeId, "?page=0&taille=1");

    assertThat(page.body()).contains("\"total\":2", "\"taille\":1", "\"prixProposeCentimes\":2000");
    assertThat(lister(client, demandeId, "?taille=51").statusCode()).isEqualTo(400);
  }

  @Test
  void les_offres_de_la_demande_d_un_autre_client_repondent_404() throws Exception {
    String victime = comptes.inscrireEtConnecter("recues.victime@exemple.fr", "CLIENT");
    Long demandeId = demandes.creerEtPublier(victime, specialiteId, "Fuite", "1 rue A");
    proposer(comptes.creerArtisan("recues.v@exemple.fr", specialiteId, true), demandeId, 77_777);
    String intrus = comptes.inscrireEtConnecter("recues.intrus@exemple.fr", "CLIENT");

    HttpResponse<String> reponse = lister(intrus, demandeId, "");

    assertThat(reponse.statusCode()).isEqualTo(404);
    assertThat(reponse.body()).doesNotContain("77777");
    assertThat(lister(intrus, 999_999L, "").statusCode()).isEqualTo(404);
  }

  @Test
  void un_artisan_ou_un_administrateur_recoit_403_et_sans_jeton_401() throws Exception {
    String artisan = comptes.inscrireEtConnecter("recues.role.artisan@exemple.fr", "ARTISAN");
    String admin = comptes.connecterAdministrateur("recues.role.admin@exemple.fr");

    assertThat(lister(artisan, 1L, "").statusCode()).isEqualTo(403);
    assertThat(lister(admin, 1L, "").statusCode()).isEqualTo(403);
    assertThat(lister(null, 1L, "").statusCode()).isEqualTo(401);
    assertThat(lister(artisan, 1L, "/1").statusCode()).isEqualTo(403);
    assertThat(lister(admin, 1L, "/1").statusCode()).isEqualTo(403);
    assertThat(lister(null, 1L, "/1").statusCode()).isEqualTo(401);
  }

  private HttpResponse<String> lister(String jeton, Long demandeId, String parametres)
      throws Exception {
    return requetes.envoyer(
        "GET", DemandesDeTest.DEMANDES + "/" + demandeId + "/offres" + parametres, null, jeton);
  }

  private void proposer(String jetonArtisan, Long demandeId, long prix) throws Exception {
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
  }

  @Test
  void aucune_offre_ne_donne_une_page_vide() throws Exception {
    String client = comptes.inscrireEtConnecter("recues.vide@exemple.fr", "CLIENT");
    Long demandeId = demandes.creer(client, specialiteId, "Brouillon", "1 rue A");

    HttpResponse<String> reponse = lister(client, demandeId, "");

    assertThat(reponse.statusCode()).isEqualTo(200);
    assertThat(reponse.body()).contains("\"total\":0", "\"elements\":[]");
  }
}
