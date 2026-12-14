package fr.bahi27.domain.mission;

/** Filtres de la liste des missions vue par l'ADMIN ; chaque critere est facultatif. */
public record FiltreMissions(StatutMission statut, Long offreId) {

  public static FiltreMissions aucun() {
    return new FiltreMissions(null, null);
  }
}
