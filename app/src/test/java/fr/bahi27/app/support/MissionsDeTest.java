package fr.bahi27.app.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Va jusqu'a la mission par l'API : offre de l'artisan puis acceptation par le client. */
public final class MissionsDeTest {

  public static final String CLIENT = "/api/clients/moi/missions";
  public static final String ARTISAN = "/api/artisans/moi/missions";

  private static final Pattern MISSION_ID = Pattern.compile("\"missionId\":(\\d+)");

  private final RequetesHttp requetes;

  public MissionsDeTest(RequetesHttp requetes) {
    this.requetes = requetes;
  }

  /** Rend l'identifiant de la mission creee pour une demande deja publiee. */
  public Long creer(String jetonClient, String jetonArtisan, Long demandeId) throws Exception {
    String acceptation =
        DemandesDeTest.DEMANDES
            + "/"
            + demandeId
            + "/offres/"
            + proposer(jetonArtisan, demandeId)
            + "/acceptation";
    HttpResponse<String> reponse = requetes.envoyer("POST", acceptation, null, jetonClient);
    assertThat(reponse.statusCode()).isEqualTo(200);
    Matcher matcher = MISSION_ID.matcher(reponse.body());
    assertThat(matcher.find()).isTrue();
    return Long.valueOf(matcher.group(1));
  }

  /** Rend l'identifiant de l'offre. */
  public Long proposer(String jetonArtisan, Long demandeId) throws Exception {
    String corps =
        """
        {"prixProposeCentimes":45000,"description":"Intervention","dureeEstimeeHeures":2.0,
         "dateExpiration":"%s"}
        """
            .formatted(dans(7));
    HttpResponse<String> offre =
        requetes.envoyer(
            "POST", "/api/artisans/moi/demandes/" + demandeId + "/offres", corps, jetonArtisan);
    assertThat(offre.statusCode()).isEqualTo(201);
    return ComptesDeTest.premierId(offre.body());
  }

  public HttpResponse<String> planifier(String jeton, Long missionId, Instant date)
      throws Exception {
    return requetes.envoyer(
        "PUT",
        ARTISAN + "/" + missionId + "/planification",
        "{\"datePlanifiee\":\"%s\"}".formatted(date),
        jeton);
  }

  /** action : demarrage, fin ou annulation ; racine : route de l'artisan ou du client. */
  public HttpResponse<String> agir(String racine, String jeton, Long missionId, String action)
      throws Exception {
    return requetes.envoyer("POST", racine + "/" + missionId + "/" + action, null, jeton);
  }

  public static Instant dans(int jours) {
    return Instant.now().plus(jours, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
  }
}
