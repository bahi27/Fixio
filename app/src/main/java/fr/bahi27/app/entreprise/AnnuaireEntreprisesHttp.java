package fr.bahi27.app.entreprise;

import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.VerificationEntreprise;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * Controle d'un SIRET dans l'API publique Annuaire des entreprises (sans cle ni compte). Une panne,
 * un delai depasse ou une reponse illisible donnent {@link ResultatAnnuaire#NON_CONTROLE} :
 * l'inscription de l'artisan n'est jamais bloquee par l'annuaire, l'administrateur verifie.
 */
public class AnnuaireEntreprisesHttp implements VerificationEntreprise {

  private static final Logger JOURNAL = LoggerFactory.getLogger(AnnuaireEntreprisesHttp.class);
  private static final int STATUT_OK = 200;

  private final HttpClient client;
  private final ObjectMapper lecteur;
  private final URI adresse;
  private final Duration delai;

  public AnnuaireEntreprisesHttp(
      HttpClient client, ObjectMapper lecteur, URI adresse, Duration delai) {
    this.client = client;
    this.lecteur = lecteur;
    this.adresse = adresse;
    this.delai = delai;
  }

  /** Client sans redirection ni cookie, avec le meme delai pour la connexion. */
  public static HttpClient clientParDefaut(Duration delai) {
    return HttpClient.newBuilder()
        .connectTimeout(delai)
        .followRedirects(HttpClient.Redirect.NEVER)
        .build();
  }

  @Override
  public ResultatAnnuaire verifier(String numeroSiret) {
    try {
      HttpResponse<String> reponse =
          client.send(requete(numeroSiret), HttpResponse.BodyHandlers.ofString());
      if (reponse.statusCode() != STATUT_OK) {
        return nonControle("statut " + reponse.statusCode());
      }
      return LectureAnnuaire.lire(lecteur, reponse.body(), numeroSiret);
    } catch (IOException | JacksonException | IllegalArgumentException panne) {
      return nonControle(panne.getClass().getSimpleName());
    } catch (InterruptedException interruption) {
      Thread.currentThread().interrupt();
      return nonControle("interruption");
    }
  }

  private HttpRequest requete(String numeroSiret) {
    if (!numeroSiret.matches("\\d{14}")) {
      throw new IllegalArgumentException("SIRET non valide");
    }
    URI uri = URI.create(adresse + "?q=" + numeroSiret + "&page=1&per_page=1");
    return HttpRequest.newBuilder(uri)
        .timeout(delai)
        .header("Accept", "application/json")
        .GET()
        .build();
  }

  /** Le SIRET n'est pas journalise : seule la cause de l'echec l'est. */
  private static ResultatAnnuaire nonControle(String cause) {
    JOURNAL.warn("Annuaire des entreprises non consulte : {}", cause);
    return ResultatAnnuaire.NON_CONTROLE;
  }
}
