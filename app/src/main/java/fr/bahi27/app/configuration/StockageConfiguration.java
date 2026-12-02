package fr.bahi27.app.configuration;

import fr.bahi27.domain.request.FileStorage;
import fr.bahi27.storage.request.LocalFileStorage;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Branche le stockage des pieces jointes sur le dossier fourni par l'environnement. */
@Configuration
public class StockageConfiguration {

  @Bean
  public FileStorage fileStorage(@Value("${bahi27.stockage.dossier}") String dossier) {
    return new LocalFileStorage(Path.of(dossier));
  }
}
