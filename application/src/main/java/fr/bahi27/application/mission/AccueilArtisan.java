package fr.bahi27.application.mission;

import fr.bahi27.domain.request.Demande;
import java.util.List;

/**
 * Accueil d'un artisan.
 *
 * @param nouvellesDemandes vide tant que son profil n'est pas verifie
 * @param aUnMetier faux tant qu'il n'a choisi aucun metier : il ne voit alors aucune demande
 */
public record AccueilArtisan(
    List<RendezVous> rendezVous,
    List<Demande> nouvellesDemandes,
    boolean profilVerifie,
    boolean aUnMetier) {

  public AccueilArtisan {
    rendezVous = List.copyOf(rendezVous);
    nouvellesDemandes = List.copyOf(nouvellesDemandes);
  }
}
