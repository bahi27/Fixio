package fr.bahi27.persistence.user;

import fr.bahi27.domain.user.Utilisateur;

/** Conversion ecrite a la main entre l'entite JPA et l'objet du domaine. */
final class UtilisateurMapper {

  private UtilisateurMapper() {}

  static Utilisateur versDomaine(UtilisateurEntity entity) {
    return new Utilisateur(
        entity.getId(),
        entity.getEmail(),
        entity.getMotDePasseHash(),
        entity.getNom(),
        entity.getPrenom(),
        entity.getTelephone(),
        entity.getRole(),
        entity.getStatut(),
        entity.getCreeLe(),
        entity.getModifieLe(),
        entity.getNbEchecsConnexion(),
        entity.getVerrouilleJusqua(),
        entity.getEmailConfirmeLe(),
        entity.getPhoto());
  }

  static UtilisateurEntity versEntite(Utilisateur utilisateur) {
    UtilisateurEntity entity =
        new UtilisateurEntity(
            utilisateur.getId(),
            utilisateur.getEmail(),
            utilisateur.getMotDePasseHash(),
            utilisateur.getNom(),
            utilisateur.getPrenom(),
            utilisateur.getTelephone(),
            utilisateur.getRole(),
            utilisateur.getStatut(),
            utilisateur.getCreeLe(),
            utilisateur.getModifieLe(),
            utilisateur.getNbEchecsConnexion(),
            utilisateur.getVerrouilleJusqua(),
            utilisateur.getEmailConfirmeLe());
    entity.definirPhoto(utilisateur.getPhoto().orElse(null));
    return entity;
  }
}
