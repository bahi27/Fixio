package fr.bahi27.app.courriel;

import fr.bahi27.domain.common.Courriel;
import java.util.Properties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.mail.javamail.JavaMailSenderImpl;

/** Choisit l'adaptateur Courriel selon bahi27.courriel.mode. */
@Configuration
public class CourrielConfiguration {

  static final int DELAI_MS = 10_000;

  @Bean
  public Courriel courriel(@Value("${bahi27.courriel.mode}") String mode, Environment env) {
    return switch (ModeCourriel.lire(mode)) {
      case SMTP ->
          new CourrielSmtp(
              serveurSmtp(env),
              env.getProperty("bahi27.application.nom"),
              env.getProperty("bahi27.courriel.expediteur"));
      case JOURNAL -> new CourrielJournal();
      case INACTIF -> new CourrielInactif();
    };
  }

  /** Pas de bean JavaMailSender : l'indicateur de sante ne contacte jamais le serveur SMTP. */
  static JavaMailSenderImpl serveurSmtp(Environment env) {
    JavaMailSenderImpl serveur = new JavaMailSenderImpl();
    serveur.setDefaultEncoding("UTF-8");
    serveur.setHost(env.getProperty("bahi27.smtp.hote"));
    serveur.setPort(env.getProperty("bahi27.smtp.port", Integer.class, 587));
    String utilisateur = env.getProperty("bahi27.smtp.utilisateur", "");
    if (!utilisateur.isBlank()) {
      serveur.setUsername(utilisateur);
      serveur.setPassword(env.getProperty("bahi27.smtp.mot-de-passe"));
    }
    serveur.setJavaMailProperties(proprietes(!utilisateur.isBlank()));
    return serveur;
  }

  /** STARTTLS exige : jamais d'identifiants ni de liens en clair sur le reseau. */
  private static Properties proprietes(boolean authentification) {
    Properties proprietes = new Properties();
    proprietes.put("mail.smtp.auth", String.valueOf(authentification));
    proprietes.put("mail.smtp.starttls.enable", "true");
    proprietes.put("mail.smtp.starttls.required", "true");
    proprietes.put("mail.smtp.connectiontimeout", String.valueOf(DELAI_MS));
    proprietes.put("mail.smtp.timeout", String.valueOf(DELAI_MS));
    proprietes.put("mail.smtp.writetimeout", String.valueOf(DELAI_MS));
    return proprietes;
  }
}
