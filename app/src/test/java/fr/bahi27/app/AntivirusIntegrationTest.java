package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.DemandesDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Mode clamav, sans profil, contre un faux clamd local qui suit le protocole INSTREAM : la reponse
 * est choisie par chaque test. Un fichier refuse n'est jamais enregistre.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class AntivirusIntegrationTest {

  private static final AtomicReference<String> REPONSE = new AtomicReference<>("stream: OK");
  private static final ServerSocket CLAMD = demarrerClamd();

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @DynamicPropertySource
  static void clamav(DynamicPropertyRegistry proprietes) {
    proprietes.add("bahi27.antivirus.mode", () -> "clamav");
    proprietes.add("bahi27.clamav.hote", () -> "127.0.0.1");
    proprietes.add("bahi27.clamav.port", CLAMD::getLocalPort);
  }

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;
  @Autowired private JdbcTemplate jdbcTemplate;

  @AfterAll
  static void arreter() throws IOException {
    CLAMD.close();
  }

  @Test
  void une_photo_saine_passe_une_infectee_est_refusee_une_panne_refuse_l_envoi() throws Exception {
    RequetesHttp requetes = new RequetesHttp(port);
    ComptesDeTest comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    DemandesDeTest demandes = new DemandesDeTest(requetes, comptes);
    String client = comptes.inscrireEtConnecter("antivirus@exemple.fr", "CLIENT");
    Long demandeId = demandes.creer(client, comptes.specialite(0), "Fuite", "1 rue A");

    REPONSE.set("stream: OK");
    demandes.ajouterPhoto(client, demandeId, "saine.png");

    REPONSE.set("stream: Eicar-Test-Signature FOUND");
    HttpResponse<String> infectee = envoyer(requetes, client, demandeId);
    assertThat(infectee.statusCode()).isEqualTo(400);
    assertThat(infectee.body()).contains("refuse par l'analyse antivirus").doesNotContain("Eicar");

    REPONSE.set("INSTREAM size limit exceeded. ERROR");
    HttpResponse<String> panne = envoyer(requetes, client, demandeId);
    assertThat(panne.statusCode()).isEqualTo(503);
    assertThat(panne.body()).contains("L'analyse antivirus ne").doesNotContain("INSTREAM");

    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM piece_jointe WHERE demande_id = ?", Long.class, demandeId))
        .isEqualTo(1);
  }

  private static HttpResponse<String> envoyer(RequetesHttp requetes, String jeton, Long demandeId)
      throws Exception {
    return requetes.envoyerFichier(
        "/api/clients/moi/demandes/" + demandeId + "/pieces-jointes",
        "photo.png",
        "image/png",
        DemandesDeTest.PNG,
        jeton);
  }

  private static ServerSocket demarrerClamd() {
    try {
      ServerSocket serveur = new ServerSocket(0);
      Thread.ofVirtual().start(() -> accepter(serveur));
      return serveur;
    } catch (IOException erreur) {
      throw new UncheckedIOException(erreur);
    }
  }

  private static void accepter(ServerSocket serveur) {
    while (!serveur.isClosed()) {
      try (Socket client = serveur.accept()) {
        DataInputStream entree = new DataInputStream(client.getInputStream());
        entree.readNBytes("zINSTREAM\0".length());
        for (int taille = entree.readInt(); taille > 0; taille = entree.readInt()) {
          entree.readNBytes(taille);
        }
        client.getOutputStream().write((REPONSE.get() + "\0").getBytes(StandardCharsets.US_ASCII));
      } catch (IOException ferme) {
        // Serveur arrete a la fin des tests.
      }
    }
  }
}
