package fr.bahi27.web.mission;

import fr.bahi27.application.mission.AccueilClient;
import java.util.List;

/**
 * Accueil du client : ses demandes avec leur etat, et son prochain rendez-vous (null s'il n'en a
 * pas). Aucune coordonnee : le detail de la mission les donne.
 */
public record AccueilClientReponse(
    List<DemandeAccueilReponse> demandes, RendezVousReponse prochainRendezVous) {

  public static AccueilClientReponse depuis(AccueilClient accueil) {
    return new AccueilClientReponse(
        accueil.demandes().stream().map(DemandeAccueilReponse::depuis).toList(),
        accueil.prochainRendezVous() == null
            ? null
            : RendezVousReponse.depuis(accueil.prochainRendezVous()));
  }
}
