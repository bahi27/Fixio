package fr.bahi27.application.mission;

import fr.bahi27.domain.request.Demande;
import java.util.List;

/**
 * Accueil d'un artisan.
 *
 * @param nouvellesDemandes vide tant que son profil n'est pas verifie
 */
public record AccueilArtisan(
    List<RendezVous> rendezVous, List<Demande> nouvellesDemandes, boolean profilVerifie) {

  public AccueilArtisan {
    rendezVous = List.copyOf(rendezVous);
    nouvellesDemandes = List.copyOf(nouvellesDemandes);
  }
}
