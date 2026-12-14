package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.DemandesDeTest;
import fr.bahi27.app.support.MissionsDeTest;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Export des donnees et suppression du compte (RGPD), lancement reel sans profil. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class DonneesPersonnellesIntegrationTest {

  private static final String EXPORT = "/api/utilisateurs/moi/export";
  private static final String SUPPRESSION = "/api/utilisateurs/moi/suppression";
  private static final String BON = "{\"motDePasse\":\"" + ComptesDeTest.MOT_DE_PASSE + "\"}";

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
  void l_export_est_une_piece_jointe_avec_ses_seules_donnees() throws Exception {
    String client =
        comptes.inscrireEtConnecter("rgpd.ana@exemple.fr", "CLIENT", "Anais", "Ana", "0612121212");
    String artisan =
        comptes.creerArtisan(
            "rgpd.art@exemple.fr", specialiteId, true, "Artisanus", "Bob", "0699999999");
    Long demandeId =
        demandes.creerEtPublier(client, specialiteId, "Fuite cuisine", "4 rue Secrete");
    new MissionsDeTest(requetes).creer(client, artisan, demandeId);

    HttpResponse<String> exportClient = requetes.envoyer("GET", EXPORT, null, client);
    HttpResponse<String> exportArtisan = requetes.envoyer("GET", EXPORT, null, artisan);

    assertThat(exportClient.statusCode()).isEqualTo(200);
    assertThat(exportClient.headers().firstValue("Content-Disposition").orElseThrow())
        .startsWith("attachment");
    assertThat(exportClient.headers().firstValue("Cache-Control").orElseThrow())
        .contains("no-store");
    assertThat(exportClient.body())
        .contains("rgpd.ana@exemple.fr", "0612121212", "4 rue Secrete", "Fuite cuisine")
        .doesNotContain("Artisanus", "0699999999", "rgpd.art@", "$2");
    assertThat(exportArtisan.body())
        .contains(
            "rgpd.art@exemple.fr", "\"prixProposeCentimes\":45000", "\"statut\":\"PLANIFIEE\"")
        .doesNotContain("4 rue Secrete", "0612121212", "Anais", "rgpd.ana@", "$2");
    assertThat(requetes.envoyer("GET", EXPORT, null, null).statusCode()).isEqualTo(401);
  }

  @Test
  void la_suppression_exige_le_mot_de_passe_et_aucune_mission_en_cours() throws Exception {
    String client = comptes.inscrireEtConnecter("rgpd.bea@exemple.fr", "CLIENT");
    String artisan = comptes.creerArtisan("rgpd.bea.art@exemple.fr", specialiteId, true);
    Long demandeId = demandes.creerEtPublier(client, specialiteId, "Fuite", "1 rue B");
    Long missionId = new MissionsDeTest(requetes).creer(client, artisan, demandeId);
    String admin = comptes.connecterAdministrateur("rgpd.admin@exemple.fr");

    assertThat(requetes.envoyer("POST", SUPPRESSION, BON, null).statusCode()).isEqualTo(401);
    assertThat(requetes.envoyer("POST", SUPPRESSION, BON, admin).statusCode()).isEqualTo(403);
    HttpResponse<String> mauvais =
        requetes.envoyer("POST", SUPPRESSION, "{\"motDePasse\":\"faux-mot-de-passe\"}", client);
    assertThat(mauvais.statusCode()).isEqualTo(400);
    assertThat(mauvais.body()).contains("Mot de passe incorrect");
    HttpResponse<String> enCours = requetes.envoyer("POST", SUPPRESSION, BON, artisan);
    assertThat(enCours.statusCode()).isEqualTo(400);
    assertThat(enCours.body()).contains("missions planifiees ou en cours");
    assertThat(statutMission(missionId)).isEqualTo("PLANIFIEE");
  }

  @Test
  void supprimer_anonymise_le_compte_et_libere_l_adresse_email() throws Exception {
    String client = comptes.inscrireEtConnecter("rgpd.cle@exemple.fr", "CLIENT");
    Long demandeId = demandes.creerEtPublier(client, specialiteId, "Fuite chez Cle", "8 rue Cle");

    HttpResponse<String> reponse = requetes.envoyer("POST", SUPPRESSION, BON, client);

    assertThat(reponse.statusCode()).isEqualTo(204);
    assertThat(requetes.envoyer("GET", "/api/utilisateurs/moi", null, client).statusCode())
        .isEqualTo(401);
    assertThat(utilisateurRepository.trouverParEmail("rgpd.cle@exemple.fr")).isEmpty();
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT titre || statut FROM demande WHERE id = ?", String.class, demandeId))
        .isEqualTo("Demande supprimeeANNULEE");
    assertThat(
            jdbcTemplate.queryForList(
                "SELECT a.rue FROM adresse a JOIN demande d ON d.adresse_id = a.id WHERE d.id = ?",
                String.class,
                demandeId))
        .containsExactly("Adresse supprimee");
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM journal_audit WHERE action = 'COMPTE_SUPPRIME' AND detail IS NULL",
                Integer.class))
        .isPositive();
    comptes.inscrireEtConnecter("rgpd.cle@exemple.fr", "CLIENT");
  }

  @Test
  void un_artisan_supprime_apres_sa_mission_perd_son_siret_et_la_rue_disparait() throws Exception {
    String client = comptes.inscrireEtConnecter("rgpd.dan@exemple.fr", "CLIENT");
    String artisan = comptes.creerArtisan("rgpd.dan.art@exemple.fr", specialiteId, true);
    Long demandeId = demandes.creerEtPublier(client, specialiteId, "Fuite", "5 rue Dan");
    Long missionId = new MissionsDeTest(requetes).creer(client, artisan, demandeId);
    jdbcTemplate.update("UPDATE mission SET statut = 'TERMINEE' WHERE id = ?", missionId);

    assertThat(requetes.envoyer("POST", SUPPRESSION, BON, artisan).statusCode()).isEqualTo(204);

    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT coalesce(p.numero_siret, 'nul') || p.nom_affichage FROM profil_artisan p"
                    + " JOIN utilisateur u ON u.id = p.utilisateur_id WHERE u.email LIKE 'compte-supprime-%'"
                    + " AND p.id = (SELECT o.artisan_id FROM offre o JOIN mission m ON m.offre_id = o.id"
                    + " WHERE m.id = ?)",
                String.class, missionId))
        .isEqualTo("nulCompte supprime");
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT rue FROM mission WHERE id = ?", String.class, missionId))
        .isEqualTo("Adresse supprimee");
    assertThat(
            requetes.envoyer("GET", "/api/clients/moi/missions/" + missionId, null, client).body())
        .doesNotContain("5 rue Dan");
  }

  private String statutMission(Long missionId) {
    return jdbcTemplate.queryForObject(
        "SELECT statut FROM mission WHERE id = ?", String.class, missionId);
  }
}
