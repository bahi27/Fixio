package fr.bahi27.application.request;

import fr.bahi27.application.catalog.HabilitationArtisan;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.OffreRepository;
import java.time.Instant;
import java.util.List;

/** Offres de l'artisan connecte : proposer et modifier exigent un profil verifie. */
public class OffreArtisanService {

  private final DemandeArtisanService demandeArtisanService;
  private final OffreRepository offreRepository;
  private final Transaction transaction;

  public OffreArtisanService(
      DemandeArtisanService demandeArtisanService,
      OffreRepository offreRepository,
      Transaction transaction) {
    this.demandeArtisanService = demandeArtisanService;
    this.offreRepository = offreRepository;
    this.transaction = transaction;
  }

  /** Une seule offre par demande, meme retiree : l'artisan ne peut pas la refaire. */
  public Offre proposer(Long artisanUtilisateurId, Long demandeId, OffreCommand commande) {
    return transaction.executer(
        () -> {
          HabilitationArtisan habilitation =
              demandeArtisanService.habilitationVerifiee(artisanUtilisateurId);
          Demande demande = demandeArtisanService.consulter(artisanUtilisateurId, demandeId);
          verifierPeutProposer(demande, habilitation.profilId());
          return offreRepository.sauvegarder(nouvelleOffre(demandeId, habilitation, commande));
        });
  }

  public Offre modifier(Long artisanUtilisateurId, Long offreId, OffreCommand commande) {
    return transaction.executer(
        () -> {
          HabilitationArtisan habilitation =
              demandeArtisanService.habilitationVerifiee(artisanUtilisateurId);
          Offre offre = trouverSienne(habilitation.profilId(), offreId);
          offre.modifier(
              commande.prixProposeCentimes(),
              commande.description(),
              commande.dureeEstimeeHeures(),
              commande.dateExpiration(),
              Instant.now());
          return offreRepository.sauvegarder(offre);
        });
  }

  /** Retirer reste possible meme si le profil n'est plus verifie : c'est un renoncement. */
  public Offre retirer(Long artisanUtilisateurId, Long offreId) {
    return transaction.executer(
        () -> {
          Long profilId = demandeArtisanService.habilitation(artisanUtilisateurId).profilId();
          Offre offre = trouverSienne(profilId, offreId);
          offre.retirer(Instant.now());
          return offreRepository.sauvegarder(offre);
        });
  }

  public PageResultat<Offre> listerSiennes(Long artisanUtilisateurId, PageRequete page) {
    Long profilId = demandeArtisanService.habilitation(artisanUtilisateurId).profilId();
    if (profilId == null) {
      return new PageResultat<>(List.of(), 0);
    }
    return offreRepository.trouverParArtisan(profilId, page);
  }

  private void verifierPeutProposer(Demande demande, Long profilId) {
    if (!demande.peutRecevoirOffre()) {
      throw new RegleMetierException("Cette demande ne recoit plus d'offre");
    }
    if (offreRepository.trouverParDemandeEtArtisan(demande.getId(), profilId).isPresent()) {
      throw new RegleMetierException("Vous avez deja fait une offre sur cette demande");
    }
    Offre.verifierQuota(offreRepository.compterEnAttente(profilId));
  }

  /** Offre absente ou d'un autre artisan : meme reponse, son existence n'est pas revelee. */
  private Offre trouverSienne(Long profilId, Long offreId) {
    return offreRepository
        .trouverParId(offreId)
        .filter(offre -> offre.getArtisanId().equals(profilId))
        .orElseThrow(() -> new RessourceIntrouvableException("Offre introuvable"));
  }

  private static Offre nouvelleOffre(
      Long demandeId, HabilitationArtisan habilitation, OffreCommand commande) {
    return new Offre(
        demandeId,
        habilitation.profilId(),
        commande.prixProposeCentimes(),
        commande.description(),
        commande.dureeEstimeeHeures(),
        commande.dateExpiration(),
        Instant.now());
  }
}
