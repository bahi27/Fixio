package fr.bahi27.app.paiement;

import fr.bahi27.app.entreprise.AnnuaireEntreprisesHttp;
import fr.bahi27.domain.payment.Paiement;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import tools.jackson.databind.ObjectMapper;

/** Choisit l'adaptateur Paiement selon bahi27.paiement.mode. */
@Configuration
public class PaiementConfiguration {

  static final Duration DELAI = Duration.ofSeconds(10);
  static final String LIVE_REFUSE =
      "Cle Stripe live refusee : BAHI27_STRIPE_LIVE=true seulement apres les etapes de"
          + " docs/paiement.md";

  /** Une cle live debite de vrais clients : son usage est une decision humaine explicite. */
  static boolean estLive(String cle) {
    return cle.startsWith("sk_live_") || cle.startsWith("rk_live_");
  }

  @Bean
  public Paiement paiement(
      @Value("${bahi27.paiement.mode}") String mode, Environment env, ObjectMapper lecteur) {
    return switch (ModePaiement.lire(mode)) {
      case INACTIF -> new PaiementInactif();
      case SIMULATION -> new PaiementSimule();
      case STRIPE -> stripe(env, lecteur);
    };
  }

  private static PaiementStripe stripe(Environment env, ObjectMapper lecteur) {
    String cle = env.getRequiredProperty("bahi27.stripe.cle-secrete");
    if (estLive(cle) && !env.getProperty("bahi27.stripe.live", Boolean.class, false)) {
      throw new IllegalStateException(LIVE_REFUSE);
    }
    PaiementStripe.ConfigurationStripe configuration =
        new PaiementStripe.ConfigurationStripe(
            URI.create(env.getProperty("bahi27.stripe.api", "https://api.stripe.com")),
            cle,
            DELAI,
            env.getRequiredProperty("bahi27.application.nom"));
    return new PaiementStripe(
        AnnuaireEntreprisesHttp.clientParDefaut(DELAI),
        lecteur,
        configuration,
        signatures(env),
        Clock.systemUTC());
  }

  /** Secret de la plateforme, puis celui des comptes connectes s'il est fourni. */
  static List<SignatureStripe> signatures(Environment env) {
    List<SignatureStripe> signatures = new ArrayList<>();
    signatures.add(new SignatureStripe(env.getRequiredProperty("bahi27.stripe.secret-webhook")));
    String connect = env.getProperty("bahi27.stripe.secret-webhook-connect", "");
    if (!connect.isBlank()) {
      signatures.add(new SignatureStripe(connect));
    }
    return signatures;
  }
}
