package fr.bahi27.application.rgpd;

import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.DemandeRepository;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.OffreRepository;
import fr.bahi27.domain.request.PieceJointe;
import fr.bahi27.domain.request.PieceJointeRepository;
import fr.bahi27.domain.request.StatutDemande;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Demandes d'un client qui supprime son compte : les ouvertes sont annulees (offres en attente
 * refusees), toutes perdent leur texte et leurs photos. Rend les cles des fichiers a effacer.
 */
public class NettoyageDemandesClient {

  private final DemandeRepository demandeRepository;
  private final OffreRepository offreRepository;
  private final PieceJointeRepository pieceJointeRepository;

  public NettoyageDemandesClient(
      DemandeRepository demandeRepository,
      OffreRepository offreRepository,
      PieceJointeRepository pieceJointeRepository) {
    this.demandeRepository = demandeRepository;
    this.offreRepository = offreRepository;
    this.pieceJointeRepository = pieceJointeRepository;
  }

  public List<String> anonymiser(Long clientId, Instant maintenant) {
    List<String> fichiers = new ArrayList<>();
    for (Demande demande :
        Pages.toutes(page -> demandeRepository.trouverParClient(clientId, page))) {
      fermerSiOuverte(demande, maintenant);
      demande.anonymiser(maintenant);
      demandeRepository.sauvegarder(demande);
      fichiers.addAll(supprimerPhotos(demande.getId()));
    }
    return fichiers;
  }

  private void fermerSiOuverte(Demande demande, Instant maintenant) {
    if (demande.getStatut() != StatutDemande.BROUILLON
        && demande.getStatut() != StatutDemande.PUBLIEE) {
      return;
    }
    demande.annuler(maintenant);
    for (Offre offre : offreRepository.trouverParDemande(demande.getId())) {
      if (offre.estEnAttente()) {
        offre.refuser(maintenant);
        offreRepository.sauvegarder(offre);
      }
    }
  }

  private List<String> supprimerPhotos(Long demandeId) {
    List<String> cles = new ArrayList<>();
    for (PieceJointe piece : pieceJointeRepository.trouverParDemande(demandeId)) {
      cles.add(piece.getCleStockage());
      pieceJointeRepository.supprimer(piece.getId());
    }
    return cles;
  }
}
