package fr.bahi27.application.request;

import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.OffreRepository;
import java.time.Instant;

/** Quand une demande publiee est annulee, ses offres en attente sont refusees. */
final class OffresEnAttente {

  private OffresEnAttente() {}

  static void refuser(OffreRepository offreRepository, Long demandeId, Instant maintenant) {
    for (Offre offre : offreRepository.trouverParDemande(demandeId)) {
      if (offre.estEnAttente()) {
        offre.refuser(maintenant);
        offreRepository.sauvegarder(offre);
      }
    }
  }
}
