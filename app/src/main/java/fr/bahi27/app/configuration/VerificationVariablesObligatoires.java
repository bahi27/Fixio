package fr.bahi27.app.configuration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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

  static final String COURRIEL_MODE = "BAHI27_COURRIEL_MODE";

  static final List<String> COURRIEL_SMTP =
      List.of("BAHI27_SMTP_HOTE", "BAHI27_COURRIEL_EXPEDITEUR");

  static final String PAIEMENT_MODE = "BAHI27_PAIEMENT_MODE";

  static final List<String> PAIEMENT_STRIPE =
      List.of("BAHI27_STRIPE_CLE_SECRETE", "BAHI27_STRIPE_SECRET_WEBHOOK");

  static final String ANTIVIRUS_MODE = "BAHI27_ANTIVIRUS_MODE";

  static final String CLAMAV_HOTE = "BAHI27_CLAMAV_HOTE";

  private static final Profiles DEVELOPPEMENT = Profiles.of("dev & !prod");

  @Override
  public void onApplicationEvent(ApplicationEnvironmentPreparedEvent evenement) {
    verifier(evenement.getEnvironment());
  }

  static void verifier(Environment environnement) {
    if (environnement.acceptsProfiles(DEVELOPPEMENT)) {
      return;
    }
    List<String> problemes = new ArrayList<>(variablesManquantes(environnement));
    problemes.addAll(problemesCourriel(environnement));
    problemes.addAll(problemesPaiement(environnement));
    problemes.addAll(problemesAntivirus(environnement));
    if (!OriginesAutorisees.sontSures(valeur(environnement, ORIGINES))) {
      problemes.add(
          ORIGINES + " n'accepte que des adresses https://domaine, separees par des virgules");
    }
    if (!problemes.isEmpty()) {
      throw new ConfigurationInvalideException(problemes);
    }
  }

  private static List<String> variablesManquantes(Environment environnement) {
    return OBLIGATOIRES.stream()
        .filter(variable -> valeur(environnement, variable).isBlank())
        .map(variable -> "la variable d'environnement " + variable + " est obligatoire")
        .toList();
  }

  /** Le mode journal ecrit les liens a usage unique dans les journaux : jamais en production. */
  static List<String> problemesCourriel(Environment environnement) {
    String mode = valeur(environnement, COURRIEL_MODE).strip().toLowerCase(Locale.ROOT);
    if (mode.equals("journal")) {
      return List.of(COURRIEL_MODE + "=journal est reserve au profil dev");
    }
    if (!mode.isEmpty() && !mode.equals("smtp")) {
      return List.of();
    }
    return COURRIEL_SMTP.stream()
        .filter(variable -> valeur(environnement, variable).isBlank())
        .map(
            variable -> "la variable d'environnement " + variable + " est obligatoire en mode smtp")
        .toList();
  }

  /** La simulation accepte tout paiement : jamais hors developpement. */
  static List<String> problemesPaiement(Environment environnement) {
    String mode = valeur(environnement, PAIEMENT_MODE).strip().toLowerCase(Locale.ROOT);
    if (mode.equals("simulation")) {
      return List.of(PAIEMENT_MODE + "=simulation est reserve au profil dev");
    }
    if (!mode.equals("stripe")) {
      return List.of();
    }
    return PAIEMENT_STRIPE.stream()
        .filter(variable -> valeur(environnement, variable).isBlank())
        .map(
            variable ->
                "la variable d'environnement " + variable + " est obligatoire en mode stripe")
        .toList();
  }

  /** Une valeur inconnue serait lue comme inactif : elle est refusee, comme un hote manquant. */
  static List<String> problemesAntivirus(Environment environnement) {
    String mode = valeur(environnement, ANTIVIRUS_MODE).strip().toLowerCase(Locale.ROOT);
    if (!mode.isEmpty() && !mode.equals("inactif") && !mode.equals("clamav")) {
      return List.of(ANTIVIRUS_MODE + " vaut clamav ou inactif");
    }
    if (mode.equals("clamav") && valeur(environnement, CLAMAV_HOTE).isBlank()) {
      return List.of(
          "la variable d'environnement " + CLAMAV_HOTE + " est obligatoire en mode clamav");
    }
    return List.of();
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
