package fr.bahi27.app.support;

import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.VerificationEntreprise;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Faux annuaire des entreprises, trouve par le scan de {@code fr.bahi27} dans chaque test Spring :
 * aucun test n'appelle le reseau. Un SIRET inconnu est ACTIF ; un test peut en declarer d'autres.
 */
@Configuration
public class FauxAnnuaireConfiguration {

  private static final Map<String, ResultatAnnuaire> REPONSES = new ConcurrentHashMap<>();

  public static void declarer(String siret, ResultatAnnuaire resultat) {
    REPONSES.put(siret, resultat);
  }

  @Bean
  @Primary
  public VerificationEntreprise fauxAnnuaire() {
    return siret -> REPONSES.getOrDefault(siret, ResultatAnnuaire.ACTIF);
  }
}
