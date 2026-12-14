package fr.bahi27.web.user;

import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import java.time.Instant;

/**
 * Compte vu par l'ADMIN dans la liste : email masque, jamais de nom, telephone, adresse ni
 * empreinte de mot de passe.
 */
public record UtilisateurAdminReponse(
    Long id, String emailMasque, Role role, StatutUtilisateur statut, Instant creeLe) {

  public static UtilisateurAdminReponse depuis(Utilisateur utilisateur) {
    return new UtilisateurAdminReponse(
        utilisateur.getId(),
        utilisateur.emailMasque(),
        utilisateur.getRole(),
        utilisateur.getStatut(),
        utilisateur.getCreeLe());
  }
}
