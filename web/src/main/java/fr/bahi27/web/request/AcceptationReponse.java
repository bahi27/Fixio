package fr.bahi27.web.request;

import fr.bahi27.application.request.OffreAcceptee;
import fr.bahi27.domain.request.StatutDemande;
import fr.bahi27.domain.request.StatutOffre;

/** Resultat d'une acceptation : l'offre est ACCEPTEE et la demande ATTRIBUEE. */
public record AcceptationReponse(
    Long offreId,
    Long demandeId,
    Long prixCentimes,
    StatutOffre statutOffre,
    StatutDemande statutDemande) {

  public static AcceptationReponse depuis(OffreAcceptee acceptee) {
    return new AcceptationReponse(
        acceptee.offreId(),
        acceptee.demandeId(),
        acceptee.prixCentimes(),
        StatutOffre.ACCEPTEE,
        StatutDemande.ATTRIBUEE);
  }
}
