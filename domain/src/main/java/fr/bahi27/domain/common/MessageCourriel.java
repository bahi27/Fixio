package fr.bahi27.domain.common;

/**
 * Courriel en texte seul. Le corps ne contient jamais de mot de passe ni de coordonnees ; un lien
 * de confirmation ou de reinitialisation y figure en clair, il ne vaut qu'une fois.
 */
public record MessageCourriel(String destinataire, String sujet, String corps) {

  public MessageCourriel {
    if (destinataire == null || destinataire.isBlank() || !destinataire.contains("@")) {
      throw new RegleMetierException("Le destinataire du courriel est invalide");
    }
    if (sujet == null || sujet.isBlank() || corps == null || corps.isBlank()) {
      throw new RegleMetierException("Un courriel exige un sujet et un corps");
    }
  }
}
