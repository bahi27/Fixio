package fr.bahi27.domain.notification;

/**
 * Evenements notifies. La cible est une demande (nouvelle demande, nouvelle offre), un avis (nouvel
 * avis) ou une mission (tous les autres).
 */
public enum TypeNotification {
  NOUVELLE_DEMANDE(CategorieNotification.OFFRES),
  NOUVELLE_OFFRE(CategorieNotification.OFFRES),
  OFFRE_ACCEPTEE(CategorieNotification.OFFRES),
  NOUVEAU_MESSAGE(CategorieNotification.MESSAGES),
  MISSION_PLANIFIEE(CategorieNotification.MISSIONS),
  MISSION_DEMARREE(CategorieNotification.MISSIONS),
  MISSION_TERMINEE(CategorieNotification.MISSIONS),
  MISSION_ANNULEE(CategorieNotification.MISSIONS),
  NOUVEL_AVIS(CategorieNotification.MISSIONS);

  private final CategorieNotification categorie;

  TypeNotification(CategorieNotification categorie) {
    this.categorie = categorie;
  }

  public CategorieNotification categorie() {
    return categorie;
  }
}
