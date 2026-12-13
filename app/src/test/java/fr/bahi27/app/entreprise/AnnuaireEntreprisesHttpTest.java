package fr.bahi27.app.entreprise;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.domain.catalog.ResultatAnnuaire;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/** Adaptateur de l'annuaire teste avec un client simule : aucun appel reseau. */
class AnnuaireEntreprisesHttpTest {

  private static final String SIRET = "73282932000074";
  private static final URI ADRESSE = URI.create("https://annuaire.exemple/search");
  private static final Duration DELAI = Duration.ofSeconds(2);
  private static final ObjectMapper LECTEUR = JsonMapper.builder().build();

  @AfterEach
  void effacerInterruption() {
    Thread.interrupted();
  }

  @Test
  void un_etablissement_actif_est_reconnu() {
    ClientHttpSimule client = ClientHttpSimule.repondant(200, reponse(SIRET, "A"));

    assertThat(annuaire(client).verifier(SIRET)).isEqualTo(ResultatAnnuaire.ACTIF);
    assertThat(client.recues.getFirst().uri())
        .hasToString("https://annuaire.exemple/search?q=" + SIRET + "&page=1&per_page=1");
    assertThat(client.recues.getFirst().timeout()).contains(DELAI);
  }

  @Test
  void un_etablissement_ferme_est_reconnu() {
    assertThat(verifierAvec(200, reponse(SIRET, "F"))).isEqualTo(ResultatAnnuaire.FERME);
  }

  @Test
  void un_siret_absent_des_resultats_est_introuvable() {
    assertThat(verifierAvec(200, "{\"results\":[],\"total_results\":0}"))
        .isEqualTo(ResultatAnnuaire.INTROUVABLE);
    assertThat(verifierAvec(200, reponse("35600000000048", "A")))
        .isEqualTo(ResultatAnnuaire.INTROUVABLE);
  }

  @Test
  void une_reponse_en_erreur_ou_illisible_n_est_pas_un_controle() {
    assertThat(verifierAvec(429, "{}")).isEqualTo(ResultatAnnuaire.NON_CONTROLE);
    assertThat(verifierAvec(500, "panne")).isEqualTo(ResultatAnnuaire.NON_CONTROLE);
    assertThat(verifierAvec(200, "<html>")).isEqualTo(ResultatAnnuaire.NON_CONTROLE);
  }

  @Test
  void un_delai_depasse_ou_une_coupure_ne_bloquent_pas() {
    assertThat(
            annuaire(ClientHttpSimule.echouant(new HttpTimeoutException("delai"))).verifier(SIRET))
        .isEqualTo(ResultatAnnuaire.NON_CONTROLE);
    assertThat(annuaire(ClientHttpSimule.echouant(new IOException("coupure"))).verifier(SIRET))
        .isEqualTo(ResultatAnnuaire.NON_CONTROLE);
  }

  @Test
  void une_interruption_est_rendue_au_fil() {
    ResultatAnnuaire resultat =
        annuaire(ClientHttpSimule.echouant(new InterruptedException())).verifier(SIRET);

    assertThat(resultat).isEqualTo(ResultatAnnuaire.NON_CONTROLE);
    assertThat(Thread.currentThread().isInterrupted()).isTrue();
  }

  @Test
  void seul_un_siret_de_14_chiffres_part_vers_l_annuaire() {
    ClientHttpSimule client = ClientHttpSimule.repondant(200, reponse(SIRET, "A"));

    assertThat(annuaire(client).verifier("7328&q=autre")).isEqualTo(ResultatAnnuaire.NON_CONTROLE);
    assertThat(client.recues).isEmpty();
  }

  @Test
  void le_client_par_defaut_ne_suit_pas_les_redirections() {
    HttpClient client = AnnuaireEntreprisesHttp.clientParDefaut(DELAI);

    assertThat(client.followRedirects()).isEqualTo(HttpClient.Redirect.NEVER);
    assertThat(client.connectTimeout()).contains(DELAI);
  }

  private static ResultatAnnuaire verifierAvec(int statut, String corps) {
    return annuaire(ClientHttpSimule.repondant(statut, corps)).verifier(SIRET);
  }

  private static AnnuaireEntreprisesHttp annuaire(HttpClient client) {
    return new AnnuaireEntreprisesHttp(client, LECTEUR, ADRESSE, DELAI);
  }

  /** Extrait de la vraie reponse de l'API, reduit aux champs lus. */
  private static String reponse(String siret, String etat) {
    return """
        {"results":[{"siren":"%s","etat_administratif":"A",
          "matching_etablissements":[{"siret":"%s","etat_administratif":"%s"}]}],
         "total_results":1}
        """
        .formatted(siret.substring(0, 9), siret, etat);
  }
}
