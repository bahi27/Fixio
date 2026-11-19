package fr.bahi27.domain.user;

import fr.bahi27.domain.common.RegleMetierException;
import java.nio.charset.StandardCharsets;

/** Politique de mot de passe : longueur seulement, sans regle de composition. */
public final class RegleMotDePasse {

  public static final int LONGUEUR_MINIMALE = 12;

  /** BCrypt ignore silencieusement ce qui depasse 72 octets : on refuse au-dela. */
  public static final int LONGUEUR_MAXIMALE_OCTETS = 72;

  private RegleMotDePasse() {}

  public static void valider(String motDePasse) {
    if (motDePasse == null || motDePasse.isBlank()) {
      throw new RegleMetierException("Le mot de passe est obligatoire");
    }
    if (!motDePasse.equals(motDePasse.trim())) {
      throw new RegleMetierException(
          "Le mot de passe ne doit pas commencer ou finir par un espace");
    }
    if (motDePasse.length() < LONGUEUR_MINIMALE) {
      throw new RegleMetierException(
          "Le mot de passe doit contenir au moins " + LONGUEUR_MINIMALE + " caracteres");
    }
    if (motDePasse.getBytes(StandardCharsets.UTF_8).length > LONGUEUR_MAXIMALE_OCTETS) {
      throw new RegleMetierException("Le mot de passe ne doit pas depasser 72 octets");
    }
  }
}
