package fr.bahi27.persistence.user;

import fr.bahi27.domain.user.Jeton;

/** Conversion ecrite a la main entre l'entite JPA et le jeton du domaine. */
final class JetonMapper {

  private JetonMapper() {}

  static Jeton versDomaine(JetonEntity entity) {
    return new Jeton(
        entity.getId(),
        entity.getUtilisateurId(),
        entity.getEmpreinte(),
        entity.getCreeLe(),
        entity.getExpireLe(),
        entity.getRevoqueLe());
  }

  static JetonEntity versEntite(Jeton jeton) {
    return new JetonEntity(
        jeton.getId(),
        jeton.getUtilisateurId(),
        jeton.getEmpreinte(),
        jeton.getCreeLe(),
        jeton.getExpireLe(),
        jeton.getRevoqueLe());
  }
}
