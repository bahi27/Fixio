package fr.bahi27.domain.review;

/**
 * Moyenne et nombre des avis visibles d'un artisan. La moyenne est arrondie a une decimale ; elle
 * vaut 0 sans avis.
 */
public record NoteArtisan(double moyenne, int nombre) {

  public static final NoteArtisan AUCUN_AVIS = new NoteArtisan(0.0, 0);

  public NoteArtisan {
    moyenne = Math.round(moyenne * 10) / 10.0;
  }
}
