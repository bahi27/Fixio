package fr.bahi27.web.mission;

import fr.bahi27.domain.catalog.ProfilArtisan;

/** Auteur d'une offre vu par le client : son nom d'affichage, rien d'autre. */
public record ArtisanAccueilReponse(String nomAffichage) {

  static ArtisanAccueilReponse depuis(ProfilArtisan profil) {
    return new ArtisanAccueilReponse(profil.getNomAffichage());
  }
}
