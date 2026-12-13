package fr.bahi27.domain.request;

/**
 * Filtres de la liste des demandes vue par l'ADMIN ; chaque critere est facultatif.
 *
 * @param masquee vrai : seulement les masquees ; faux : seulement les visibles ; absent : toutes
 */
public record FiltreDemandes(
    StatutDemande statut, Long specialiteId, Long clientId, Boolean masquee) {

  public static FiltreDemandes aucun() {
    return new FiltreDemandes(null, null, null, null);
  }
}
