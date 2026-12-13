package fr.bahi27.domain.request;

/** Filtres de la liste des offres vue par l'ADMIN ; chaque critere est facultatif. */
public record FiltreOffres(StatutOffre statut, Long demandeId, Long artisanId) {

  public static FiltreOffres aucun() {
    return new FiltreOffres(null, null, null);
  }
}
