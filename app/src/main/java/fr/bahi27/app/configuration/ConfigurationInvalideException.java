package fr.bahi27.app.configuration;

import java.util.List;

/** La configuration de production est incomplete ou dangereuse : l'application ne demarre pas. */
public class ConfigurationInvalideException extends RuntimeException {

  private final transient List<String> problemes;

  public ConfigurationInvalideException(List<String> problemes) {
    super("Configuration invalide : " + String.join(" ; ", problemes));
    this.problemes = List.copyOf(problemes);
  }

  public List<String> getProblemes() {
    return problemes;
  }
}
