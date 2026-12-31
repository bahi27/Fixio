package fr.bahi27.web.user;

import fr.bahi27.domain.catalog.ArtisanSpecialite;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.web.catalog.ProfilArtisanReponse.SpecialiteArtisanReponse;
import java.time.Instant;
import java.util.List;

/**
 * Fiche d'un compte vue par l'ADMIN : coordonnees en clair, et metiers s'il est artisan. Jamais
 * l'empreinte du mot de passe, que personne ne peut relire. Chaque ouverture de la fiche est
 * journalisee.
 */
public record CompteFicheAdminReponse(
    Long id,
    String email,
    String nom,
    String prenom,
    String telephone,
    Role role,
    StatutUtilisateur statut,
    Instant creeLe,
    List<SpecialiteArtisanReponse> specialites) {

  public static CompteFicheAdminReponse depuis(
      Utilisateur utilisateur, List<ArtisanSpecialite> metiers) {
    return new CompteFicheAdminReponse(
        utilisateur.getId(),
        utilisateur.getEmail(),
        utilisateur.getNom(),
        utilisateur.getPrenom(),
        utilisateur.getTelephone(),
        utilisateur.getRole(),
        utilisateur.getStatut(),
        utilisateur.getCreeLe(),
        metiers.stream().map(SpecialiteArtisanReponse::depuis).toList());
  }
}
