package fr.bahi27.web.catalog;

import fr.bahi27.application.catalog.ArtisanTrouve;
import java.util.List;

/**
 * Artisan tel qu'un client le voit dans la recherche : aucun SIRET, aucun email, aucun telephone,
 * aucune adresse complete.
 */
public record ArtisanPublicReponse(
    Long id,
    String nomAffichage,
    String villeIntervention,
    String description,
    double noteMoyenne,
    int nombreAvis,
    List<SpecialitePubliqueReponse> specialites) {

  public static ArtisanPublicReponse depuis(ArtisanTrouve artisan) {
    return new ArtisanPublicReponse(
        artisan.id(),
        artisan.nomAffichage(),
        artisan.villeIntervention(),
        artisan.description(),
        artisan.noteMoyenne(),
        artisan.nombreAvis(),
        artisan.specialites().stream().map(SpecialitePubliqueReponse::depuis).toList());
  }
}
