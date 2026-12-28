package fr.bahi27.application.mission;

import java.util.List;

/**
 * Accueil d'un client.
 *
 * @param prochainRendezVous null s'il n'a aucune intervention datee a venir
 */
public record AccueilClient(List<LigneDemande> demandes, RendezVous prochainRendezVous) {

  public AccueilClient {
    demandes = List.copyOf(demandes);
  }
}
