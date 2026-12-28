package fr.bahi27.web.mission;

import fr.bahi27.domain.catalog.ProfilArtisan;

/** Auteur d'une offre vu par le client : son nom d'affichage et sa photo, rien d'autre. */
public record ArtisanAccueilReponse(String nomAffichage, String photo) {

  static ArtisanAccueilReponse depuis(ProfilArtisan profil, String photo) {
    return new ArtisanAccueilReponse(profil.getNomAffichage(), photo);
  }
}
