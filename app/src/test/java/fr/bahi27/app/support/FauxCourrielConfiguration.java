package fr.bahi27.app.support;

import fr.bahi27.domain.common.Courriel;
import fr.bahi27.domain.common.MessageCourriel;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Faux Courriel trouve par le scan de {@code fr.bahi27} dans chaque test Spring : aucun email ne
 * part, les tests les lisent ici. L'adaptateur SMTP reste configure comme en production.
 */
@Configuration
public class FauxCourrielConfiguration {

  private static final List<MessageCourriel> ENVOYES = new CopyOnWriteArrayList<>();

  @Bean
  @Primary
  public Courriel fauxCourriel() {
    return ENVOYES::add;
  }

  /** Dernier email recu a cette adresse ; les tests partagent le contexte, donc on filtre. */
  public static Optional<MessageCourriel> dernierPour(String destinataire) {
    return ENVOYES.reversed().stream()
        .filter(message -> message.destinataire().equals(destinataire))
        .findFirst();
  }

  public static List<MessageCourriel> pour(String destinataire) {
    return ENVOYES.stream().filter(m -> m.destinataire().equals(destinataire)).toList();
  }

  /** Jeton du lien du dernier email recu a cette adresse. */
  public static String dernierJetonPour(String destinataire) {
    String corps = dernierPour(destinataire).orElseThrow().corps();
    int debut = corps.indexOf("#jeton=") + "#jeton=".length();
    return corps.substring(debut).split("\\s")[0];
  }
}
