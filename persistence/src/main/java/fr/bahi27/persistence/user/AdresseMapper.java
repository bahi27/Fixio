package fr.bahi27.persistence.user;

import fr.bahi27.domain.user.Adresse;

/** Conversion ecrite a la main entre l'entite JPA et l'objet du domaine. */
final class AdresseMapper {

  private AdresseMapper() {}

  static Adresse versDomaine(AdresseEntity entity) {
    return new Adresse(
        entity.getId(),
        entity.getUtilisateurId(),
        entity.getRue(),
        entity.getCodePostal(),
        entity.getVille(),
        entity.getPays(),
        entity.isParDefaut(),
        entity.getCreeLe(),
        entity.getModifieLe(),
        entity.getSupprimeeLe());
  }

  static AdresseEntity versEntite(Adresse adresse) {
    return new AdresseEntity(
        adresse.getId(),
        adresse.getUtilisateurId(),
        adresse.getRue(),
        adresse.getCodePostal(),
        adresse.getVille(),
        adresse.getPays(),
        adresse.estParDefaut(),
        adresse.getCreeLe(),
        adresse.getModifieLe(),
        adresse.getSupprimeeLe());
  }
}
