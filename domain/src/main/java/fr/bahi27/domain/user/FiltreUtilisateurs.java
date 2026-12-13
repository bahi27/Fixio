package fr.bahi27.domain.user;

/**
 * Criteres de la liste des comptes vue par l'ADMIN ; un critere nul n'est pas applique. L'email se
 * cherche seulement en entier, jamais par morceau : la liste ne sert pas a explorer les adresses.
 */
public record FiltreUtilisateurs(Role role, StatutUtilisateur statut, String email) {

  public FiltreUtilisateurs {
    email = email == null || email.isBlank() ? null : Utilisateur.normaliserEmail(email);
  }
}
