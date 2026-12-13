package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.FauxAnnuaireConfiguration;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.app.support.SiretsDeTest;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.VerificationEntreprise;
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

/** Le SIRET saisi passe par l'annuaire (ici le faux) ; l'administrateur voit son resultat. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class ControleAnnuaireIntegrationTest {

  private static final String PROFIL = "/api/artisans/moi/profil";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;
  @Autowired private VerificationEntreprise verificationEntreprise;

  private RequetesHttp requetes;
  private ComptesDeTest comptes;

  @BeforeEach
  void preparer() {
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
  }

  @Test
  void les_tests_utilisent_le_faux_annuaire() {
    assertThat(verificationEntreprise.verifier(SiretsDeTest.unique()))
        .isEqualTo(ResultatAnnuaire.ACTIF);
  }

  @Test
  void un_etablissement_ferme_ne_peut_pas_creer_de_profil() throws Exception {
    String siret = SiretsDeTest.unique();
    FauxAnnuaireConfiguration.declarer(siret, ResultatAnnuaire.FERME);
    String artisan = comptes.inscrireEtConnecter("artisan.ferme@exemple.fr", "ARTISAN");

    HttpResponse<String> creation = creerProfil(artisan, siret);

    assertThat(creation.statusCode()).isEqualTo(400);
    assertThat(creation.body()).contains("ferme selon l'Annuaire des entreprises");
    assertThat(requetes.envoyer("GET", PROFIL, null, artisan).statusCode()).isEqualTo(404);
  }

  @Test
  void l_administrateur_voit_un_siret_introuvable_dans_l_annuaire() throws Exception {
    String siret = SiretsDeTest.unique();
    FauxAnnuaireConfiguration.declarer(siret, ResultatAnnuaire.INTROUVABLE);
    String artisan = comptes.inscrireEtConnecter("artisan.introuvable@exemple.fr", "ARTISAN");
    String admin = comptes.connecterAdministrateur("admin.annuaire@exemple.fr");

    assertThat(creerProfil(artisan, siret).statusCode()).isEqualTo(201);

    assertThat(requetes.envoyer("GET", "/api/admin/artisans?taille=50", null, admin).body())
        .contains("\"numeroSiret\":\"" + siret + "\"", "\"resultatAnnuaire\":\"INTROUVABLE\"");
  }

  @Test
  void un_nouveau_siret_ferme_est_refuse_et_l_ancien_reste() throws Exception {
    String siret = SiretsDeTest.unique();
    String ferme = SiretsDeTest.unique();
    FauxAnnuaireConfiguration.declarer(ferme, ResultatAnnuaire.FERME);
    String artisan = comptes.inscrireEtConnecter("artisan.change.ferme@exemple.fr", "ARTISAN");
    creerProfil(artisan, siret);

    HttpResponse<String> changement =
        requetes.envoyer(
            "PUT", PROFIL + "/siret", "{\"numeroSiret\":\"%s\"}".formatted(ferme), artisan);

    assertThat(changement.statusCode()).isEqualTo(400);
    assertThat(requetes.envoyer("GET", PROFIL, null, artisan).body()).contains(siret);
  }

  private HttpResponse<String> creerProfil(String jeton, String siret) throws Exception {
    return requetes.envoyer(
        "POST",
        PROFIL,
        """
        {"nomAffichage":"Serrurerie Martin","numeroSiret":"%s","villeIntervention":"Nantes"}
        """
            .formatted(siret),
        jeton);
  }
}
