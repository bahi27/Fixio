package fr.bahi27.web.user;

import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import java.time.Instant;

/**
 * Compte vu par l'ADMIN dans la liste : email en clair pour retrouver une personne ; ni nom,
 * telephone, adresse ni empreinte de mot de passe (ils sont sur la fiche, consultation
 * journalisee).
 */
public record UtilisateurAdminReponse(
    Long id, String email, Role role, StatutUtilisateur statut, Instant creeLe) {

  public static UtilisateurAdminReponse depuis(Utilisateur utilisateur) {
    return new UtilisateurAdminReponse(
        utilisateur.getId(),
        utilisateur.getEmail(),
        utilisateur.getRole(),
        utilisateur.getStatut(),
        utilisateur.getCreeLe());
  }
}
