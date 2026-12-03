package fr.bahi27.app.configuration;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

/**
 * Refuse de demarrer si une variable obligatoire manque, avant toute connexion a la base.
 *
 * <p>Seul le profil dev en est dispense : sans profil, l'application se considere en production.
 * Les messages nomment les variables, jamais leur valeur.
 */
public class VerificationVariablesObligatoires
    implements ApplicationListener<ApplicationEnvironmentPreparedEvent>, Ordered {

  static final String ORIGINES = "BAHI27_ORIGINES_AUTORISEES";

  static final List<String> OBLIGATOIRES =
      List.of(
          "DATABASE_URL",
          "DATABASE_USERNAME",
          "DATABASE_PASSWORD",
          ORIGINES,
          "BAHI27_ADMIN_EMAIL",
          "BAHI27_ADMIN_MOT_DE_PASSE",
          "BAHI27_STOCKAGE_DOSSIER");

  private static final Profiles DEVELOPPEMENT = Profiles.of("dev & !prod");

  @Override
  public void onApplicationEvent(ApplicationEnvironmentPreparedEvent evenement) {
    verifier(evenement.getEnvironment());
  }

  static void verifier(Environment environnement) {
    if (environnement.acceptsProfiles(DEVELOPPEMENT)) {
      return;
    }
    List<String> problemes = new ArrayList<>();
    for (String variable : OBLIGATOIRES) {
      if (valeur(environnement, variable).isBlank()) {
        problemes.add("la variable d'environnement " + variable + " est obligatoire");
      }
    }
    if (!OriginesAutorisees.sontSures(valeur(environnement, ORIGINES))) {
      problemes.add(
          ORIGINES + " n'accepte que des adresses https://domaine, separees par des virgules");
    }
    if (!problemes.isEmpty()) {
      throw new ConfigurationInvalideException(problemes);
    }
  }

  private static String valeur(Environment environnement, String variable) {
    return environnement.getProperty(variable, "");
  }

  /** Apres la lecture des fichiers de configuration et la preparation des journaux. */
  @Override
  public int getOrder() {
    return Ordered.LOWEST_PRECEDENCE;
  }
}
