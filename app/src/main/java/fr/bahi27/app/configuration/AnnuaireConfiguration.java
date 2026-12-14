package fr.bahi27.app.configuration;

import fr.bahi27.app.entreprise.AnnuaireEntreprisesHttp;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.VerificationEntreprise;
import java.net.URI;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

/**
 * Controle des SIRET dans l'Annuaire des entreprises. Desactive ({@code bahi27.annuaire.actif} a
 * false), chaque SIRET est NON_CONTROLE et l'administrateur verifie seul, sur document.
 */
@Configuration
public class AnnuaireConfiguration {

  @Bean
  public VerificationEntreprise verificationEntreprise(
      @Value("${bahi27.annuaire.actif}") boolean actif,
      @Value("${bahi27.annuaire.url}") String url,
      @Value("${bahi27.annuaire.delai}") Duration delai,
      ObjectMapper lecteur) {
    if (!actif) {
      return numeroSiret -> ResultatAnnuaire.NON_CONTROLE;
    }
    return new AnnuaireEntreprisesHttp(
        AnnuaireEntreprisesHttp.clientParDefaut(delai), lecteur, URI.create(url), delai);
  }
}
