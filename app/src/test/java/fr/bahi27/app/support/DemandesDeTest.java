package fr.bahi27.app.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** Cree et publie des demandes par l'API pour les tests des artisans et des offres. */
public final class DemandesDeTest {

  public static final String DEMANDES = "/api/clients/moi/demandes";
  public static final byte[] PNG = {
    (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 13
  };

  private final RequetesHttp requetes;
  private final ComptesDeTest comptes;

  public DemandesDeTest(RequetesHttp requetes, ComptesDeTest comptes) {
    this.requetes = requetes;
    this.comptes = comptes;
  }

  /** Demande en brouillon a l'adresse donnee ; rend son identifiant. */
  public Long creer(String jetonClient, Long specialiteId, String titre, String rue)
      throws Exception {
    Long adresseId = comptes.ajouterAdresse(jetonClient, rue, "13008", "Marseille");
    String corps =
        """
        {"specialiteId":%d,"adresseId":%d,"titre":"%s","description":"Description de %s",
         "budgetMinCentimes":10000,"budgetMaxCentimes":30000,"urgence":"URGENTE",
         "dateInterventionSouhaitee":"%s"}
        """
            .formatted(
                specialiteId,
                adresseId,
                titre,
                titre,
                Instant.now().plus(5, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS));
    HttpResponse<String> reponse = requetes.envoyer("POST", DEMANDES, corps, jetonClient);
    assertThat(reponse.statusCode()).isEqualTo(201);
    return ComptesDeTest.premierId(reponse.body());
  }

  public Long creerEtPublier(String jetonClient, Long specialiteId, String titre, String rue)
      throws Exception {
    Long id = creer(jetonClient, specialiteId, titre, rue);
    publier(jetonClient, id);
    return id;
  }

  public void publier(String jetonClient, Long demandeId) throws Exception {
    HttpResponse<String> reponse =
        requetes.envoyer("POST", DEMANDES + "/" + demandeId + "/publication", null, jetonClient);
    assertThat(reponse.statusCode()).isEqualTo(200);
  }

  public Long ajouterPhoto(String jetonClient, Long demandeId, String nom) throws Exception {
    HttpResponse<String> reponse =
        requetes.envoyerFichier(
            DEMANDES + "/" + demandeId + "/pieces-jointes", nom, "image/png", PNG, jetonClient);
    assertThat(reponse.statusCode()).isEqualTo(201);
    return ComptesDeTest.premierId(reponse.body());
  }
}
