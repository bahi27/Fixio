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
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Offres de l'artisan par HTTP, sans profil. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class OffreArtisanIntegrationTest {

  private static final String OFFRES = "/api/artisans/moi/offres";
  private static final String NOM_CLIENT = "Quaresmius";
  private static final String TELEPHONE_CLIENT = "0677665544";
  private static final String RUE_CLIENT = "3 allee des Mysteres";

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
  void proposer_modifier_lister_puis_retirer_sans_fuite_du_client() throws Exception {
    Long demandeId = demandePublieeDeClientIdentifiable("parcours");
    String artisan = comptes.creerArtisan("offre.parcours@exemple.fr", specialiteId, true);

    HttpResponse<String> proposition = proposer(artisan, demandeId, offre(45_000, 7));
    assertThat(proposition.statusCode()).isEqualTo(201);
    assertThat(proposition.body())
        .contains("\"statut\":\"EN_ATTENTE\"", "\"prixProposeCentimes\":45000");
    Long offreId = ComptesDeTest.premierId(proposition.body());

    HttpResponse<String> modification =
        requetes.envoyer("PUT", OFFRES + "/" + offreId, offre(40_000, 10), artisan);
    assertThat(modification.statusCode()).isEqualTo(200);
    assertThat(modification.body()).contains("\"prixProposeCentimes\":40000");
    HttpResponse<String> detail = requetes.envoyer("GET", OFFRES + "/" + offreId, null, artisan);
    HttpResponse<String> liste = requetes.envoyer("GET", OFFRES, null, artisan);
    assertThat(liste.body()).contains("\"total\":1", "\"taille\":20", detail.body());

    HttpResponse<String> retrait =
        requetes.envoyer("POST", OFFRES + "/" + offreId + "/retrait", null, artisan);
    assertThat(retrait.statusCode()).isEqualTo(200);
    assertThat(retrait.body()).contains("\"statut\":\"RETIREE\"");
    for (String corps :
        List.of(
            proposition.body(), modification.body(), detail.body(), liste.body(), retrait.body())) {
      assertThat(corps)
          .doesNotContain(NOM_CLIENT, TELEPHONE_CLIENT, RUE_CLIENT, "clientId", "\"email\"");
    }
  }

  @Test
  void l_artisan_filtre_ses_offres_par_statut() throws Exception {
    Long demandeId = demandePublieeDeClientIdentifiable("filtre");
    String artisan = comptes.creerArtisan("offre.filtre@exemple.fr", specialiteId, true);
    proposer(artisan, demandeId, offre(1_000, 7));

    assertThat(requetes.envoyer("GET", OFFRES + "?statut=EN_ATTENTE", null, artisan).body())
        .contains("\"total\":1");
    assertThat(requetes.envoyer("GET", OFFRES + "?statut=RETIREE", null, artisan).body())
        .contains("\"total\":0");
    assertThat(requetes.envoyer("GET", OFFRES + "?statut=PERDUE", null, artisan).statusCode())
        .isEqualTo(400);
  }

  @Test
  void une_seule_offre_par_demande_meme_apres_retrait() throws Exception {
    Long demandeId = demandePublieeDeClientIdentifiable("unique");
    String artisan = comptes.creerArtisan("offre.unique@exemple.fr", specialiteId, true);
    Long offreId = ComptesDeTest.premierId(proposer(artisan, demandeId, offre(1_000, 7)).body());

    assertThat(proposer(artisan, demandeId, offre(2_000, 7)).statusCode()).isEqualTo(400);
    requetes.envoyer("POST", OFFRES + "/" + offreId + "/retrait", null, artisan);
    HttpResponse<String> nouvelle = proposer(artisan, demandeId, offre(2_000, 7));
    assertThat(nouvelle.statusCode()).isEqualTo(400);
    assertThat(nouvelle.body()).contains("Vous avez deja fait une offre sur cette demande");
    assertThat(
            requetes.envoyer("PUT", OFFRES + "/" + offreId, offre(3_000, 7), artisan).statusCode())
        .isEqualTo(400);
  }

  @Test
  void les_donnees_invalides_sont_refusees_avec_400() throws Exception {
    Long demandeId = demandePublieeDeClientIdentifiable("invalide");
    String artisan = comptes.creerArtisan("offre.invalide@exemple.fr", specialiteId, true);

    assertThat(proposer(artisan, demandeId, offre(0, 7)).statusCode()).isEqualTo(400);
    assertThat(proposer(artisan, demandeId, offre(10_000_001, 7)).statusCode()).isEqualTo(400);
    assertThat(proposer(artisan, demandeId, offre(1_000, 31)).statusCode()).isEqualTo(400);
    assertThat(proposer(artisan, demandeId, offre(1_000, -1)).statusCode()).isEqualTo(400);
    assertThat(proposer(artisan, demandeId, offre(1_000, 7).replace("2.5", "0")).statusCode())
        .isEqualTo(400);
    assertThat(requetes.envoyer("GET", OFFRES + "?taille=51", null, artisan).statusCode())
        .isEqualTo(400);
  }

  @Test
  void un_artisan_non_verifie_recoit_403_et_une_demande_hors_portee_404() throws Exception {
    String client = comptes.inscrireEtConnecter("offre.portee.client@exemple.fr", "CLIENT");
    Long brouillon = demandes.creer(client, specialiteId, "Brouillon", "1 rue A");
    Long autre =
        demandes.creerEtPublier(client, comptes.specialiteDUneAutreCategorie(), "Autre", "1 rue A");
    Long publiee = demandes.creerEtPublier(client, specialiteId, "Publiee", "1 rue A");
    String artisan = comptes.creerArtisan("offre.portee@exemple.fr", specialiteId, true);
    String nonVerifie = comptes.creerArtisan("offre.nonverifie@exemple.fr", specialiteId, false);

    assertThat(proposer(nonVerifie, publiee, offre(1_000, 7)).statusCode()).isEqualTo(403);
    for (Long id : List.of(brouillon, autre, 999_999L)) {
      assertThat(proposer(artisan, id, offre(1_000, 7)).statusCode()).isEqualTo(404);
    }
    requetes.envoyer("POST", DemandesDeTest.DEMANDES + "/" + publiee + "/annulation", null, client);
    assertThat(proposer(artisan, publiee, offre(1_000, 7)).statusCode()).isEqualTo(404);
  }

  @Test
  void l_offre_d_un_autre_artisan_repond_404() throws Exception {
    Long demandeId = demandePublieeDeClientIdentifiable("autrui");
    String auteur = comptes.creerArtisan("offre.auteur@exemple.fr", specialiteId, true);
    String intrus = comptes.creerArtisan("offre.intrus@exemple.fr", specialiteId, true);
    Long offreId = ComptesDeTest.premierId(proposer(auteur, demandeId, offre(1_000, 7)).body());

    assertThat(requetes.envoyer("PUT", OFFRES + "/" + offreId, offre(9, 7), intrus).statusCode())
        .isEqualTo(404);
    assertThat(
            requetes
                .envoyer("POST", OFFRES + "/" + offreId + "/retrait", null, intrus)
                .statusCode())
        .isEqualTo(404);
    HttpResponse<String> lecture = requetes.envoyer("GET", OFFRES + "/" + offreId, null, intrus);
    assertThat(lecture.statusCode()).isEqualTo(404);
    assertThat(requetes.envoyer("GET", OFFRES + "/999999", null, intrus).body())
        .contains("Offre introuvable");
    assertThat(lecture.body()).contains("Offre introuvable").doesNotContain("prixPropose");
    assertThat(requetes.envoyer("GET", OFFRES, null, intrus).body()).contains("\"total\":0");
  }

  @Test
  void un_client_ou_un_administrateur_recoit_403_et_sans_jeton_401() throws Exception {
    String client = comptes.inscrireEtConnecter("offre.role.client@exemple.fr", "CLIENT");
    String admin = comptes.connecterAdministrateur("offre.role.admin@exemple.fr");

    for (String jeton : List.of(client, admin)) {
      assertThat(statuts(jeton)).containsOnly(403);
    }
    assertThat(statuts(null)).containsOnly(401);
  }

  private List<Integer> statuts(String jeton) throws Exception {
    return List.of(
        proposer(jeton, 1L, offre(1_000, 7)).statusCode(),
        requetes.envoyer("GET", OFFRES, null, jeton).statusCode(),
        requetes.envoyer("GET", OFFRES + "/1", null, jeton).statusCode(),
        requetes.envoyer("PUT", OFFRES + "/1", offre(1_000, 7), jeton).statusCode(),
        requetes.envoyer("POST", OFFRES + "/1/retrait", null, jeton).statusCode());
  }

  private Long demandePublieeDeClientIdentifiable(String prefixe) throws Exception {
    String client =
        comptes.inscrireEtConnecter(
            prefixe + ".quaresmius@exemple.fr", "CLIENT", NOM_CLIENT, "Ottilie", TELEPHONE_CLIENT);
    return demandes.creerEtPublier(client, specialiteId, "Fuite " + prefixe, RUE_CLIENT);
  }

  private HttpResponse<String> proposer(String jeton, Long demandeId, String corps)
      throws Exception {
    return requetes.envoyer(
        "POST", "/api/artisans/moi/demandes/" + demandeId + "/offres", corps, jeton);
  }

  private static String offre(long prix, int joursAvantExpiration) {
    return """
        {"prixProposeCentimes":%d,"description":"Remplacement du siphon",
         "dureeEstimeeHeures":2.5,"dateExpiration":"%s"}
        """
        .formatted(
            prix,
            Instant.now()
                .plus(joursAvantExpiration, ChronoUnit.DAYS)
                .plus(1, ChronoUnit.HOURS)
                .truncatedTo(ChronoUnit.SECONDS));
  }
}
