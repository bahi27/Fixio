package fr.bahi27.app.configuration;

import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;

/** Affiche un message clair a la place d'une pile d'erreurs quand une variable manque. */
public class AnalyseConfigurationManquante
    extends AbstractFailureAnalyzer<ConfigurationInvalideException> {

  private static final String ACTION =
      "Definir ces variables d'environnement puis relancer (liste complete :"
          + " docs/mise-en-production.md). En developpement, utiliser ./run.sh (profil dev).";

  @Override
  protected FailureAnalysis analyze(Throwable racine, ConfigurationInvalideException cause) {
    String description =
        "L'application refuse de demarrer :\n  - " + String.join("\n  - ", cause.getProblemes());
    return new FailureAnalysis(description, ACTION, cause);
  }
}
