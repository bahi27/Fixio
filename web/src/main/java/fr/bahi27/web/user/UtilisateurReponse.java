package fr.bahi27.web.user;

import fr.bahi27.domain.user.PhotoProfil;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.web.common.AdressePhoto;
import java.time.Instant;

/** Vue publique d'un utilisateur : jamais le mot de passe hache. */
public record UtilisateurReponse(
    Long id,
    String email,
    String nom,
    String prenom,
    String telephone,
    Role role,
    StatutUtilisateur statut,
    boolean emailConfirme,
    String photo,
    Instant creeLe) {

  public static UtilisateurReponse depuis(Utilisateur utilisateur) {
    return new UtilisateurReponse(
        utilisateur.getId(),
        utilisateur.getEmail(),
        utilisateur.getNom(),
        utilisateur.getPrenom(),
        utilisateur.getTelephone(),
        utilisateur.getRole(),
        utilisateur.getStatut(),
        utilisateur.estEmailConfirme(),
        AdressePhoto.laSienne(utilisateur.getPhoto().map(PhotoProfil::version).orElse(null)),
        utilisateur.getCreeLe());
  }
}
