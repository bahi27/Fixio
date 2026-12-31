package fr.bahi27.web.mission;

import fr.bahi27.application.mission.AccueilArtisan;
import fr.bahi27.web.request.DemandeArtisanReponse;
import java.util.List;

/** Accueil de l'artisan : ses rendez-vous a venir et les dernieres demandes de ses metiers. */
public record AccueilArtisanReponse(
    List<RendezVousReponse> rendezVous,
    List<DemandeArtisanReponse> nouvellesDemandes,
    boolean profilVerifie,
    boolean aUnMetier) {

  public static AccueilArtisanReponse depuis(AccueilArtisan accueil) {
    return new AccueilArtisanReponse(
        accueil.rendezVous().stream().map(RendezVousReponse::depuis).toList(),
        accueil.nouvellesDemandes().stream().map(DemandeArtisanReponse::depuis).toList(),
        accueil.profilVerifie(),
        accueil.aUnMetier());
  }
}
