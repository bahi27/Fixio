package fr.bahi27.web.user;

import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import java.time.Instant;

/**
 * Fiche d'un compte vue par l'ADMIN : coordonnees en clair. Jamais l'empreinte du mot de passe, que
 * personne ne peut relire. Chaque ouverture de la fiche est journalisee.
 */
public record CompteFicheAdminReponse(
    Long id,
    String email,
    String nom,
    String prenom,
    String telephone,
    Role role,
    StatutUtilisateur statut,
    Instant creeLe) {

  public static CompteFicheAdminReponse depuis(Utilisateur utilisateur) {
    return new CompteFicheAdminReponse(
        utilisateur.getId(),
        utilisateur.getEmail(),
        utilisateur.getNom(),
        utilisateur.getPrenom(),
        utilisateur.getTelephone(),
        utilisateur.getRole(),
        utilisateur.getStatut(),
        utilisateur.getCreeLe());
  }
}
