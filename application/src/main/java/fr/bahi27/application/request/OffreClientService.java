package fr.bahi27.application.request;

import fr.bahi27.application.catalog.ArtisanPublic;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.DemandeRepository;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.OffreRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Offres recues par le client connecte, uniquement sur ses propres demandes. */
public class OffreClientService {

  private final DemandeService demandeService;
  private final DemandeRepository demandeRepository;
  private final OffreRepository offreRepository;
  private final ProfilArtisanService profilArtisanService;
  private final Transaction transaction;

  public OffreClientService(
      DemandeService demandeService,
      DemandeRepository demandeRepository,
      OffreRepository offreRepository,
      ProfilArtisanService profilArtisanService,
      Transaction transaction) {
    this.demandeService = demandeService;
    this.demandeRepository = demandeRepository;
    this.offreRepository = offreRepository;
    this.profilArtisanService = profilArtisanService;
    this.transaction = transaction;
  }

  /**
   * Une seule transaction, lectures comprises : l'offre passe ACCEPTEE, la demande ATTRIBUEE et les
   * autres offres en attente REFUSEE. La demande est enregistree en premier : deux acceptations
   * simultanees se heurtent sur sa version et la seconde echoue en entier.
   */
  public OffreAcceptee accepter(Long clientId, Long demandeId, Long offreId) {
    return transaction.executer(
        () -> {
          Demande demande = demandeService.trouverSienne(clientId, demandeId);
          Offre offre = trouverOffreDeLaDemande(demandeId, offreId);
          Instant maintenant = Instant.now();
          offre.accepter(maintenant);
          demande.attribuer(maintenant);
          demandeRepository.sauvegarder(demande);
          offreRepository.sauvegarder(offre);
          refuserLesAutres(demandeId, offreId, maintenant);
          return new OffreAcceptee(
              offreId,
              demandeId,
              clientId,
              demande.getAdresseId(),
              offre.getArtisanId(),
              offre.getPrixProposeCentimes());
        });
  }

  private Offre trouverOffreDeLaDemande(Long demandeId, Long offreId) {
    return offreRepository
        .trouverParId(offreId)
        .filter(offre -> offre.getDemandeId().equals(demandeId))
        .orElseThrow(() -> new RessourceIntrouvableException("Offre introuvable"));
  }

  private void refuserLesAutres(Long demandeId, Long offreAccepteeId, Instant maintenant) {
    for (Offre autre : offreRepository.trouverParDemande(demandeId)) {
      if (!autre.getId().equals(offreAccepteeId) && autre.estEnAttente()) {
        autre.refuser(maintenant);
        offreRepository.sauvegarder(autre);
      }
    }
  }

  /** Les profils de la page sont lus en une seule fois, pas un par offre. */
  public PageResultat<OffreRecue> listerRecues(Long clientId, Long demandeId, PageRequete page) {
    Demande demande = demandeService.trouverSienne(clientId, demandeId);
    PageResultat<Offre> offres = offreRepository.trouverParDemande(demandeId, page);
    Map<Long, ArtisanPublic> artisans = artisansDe(offres.elements(), demande.getSpecialiteId());
    List<OffreRecue> recues = new ArrayList<>();
    for (Offre offre : offres.elements()) {
      recues.add(new OffreRecue(offre, artisans.get(offre.getArtisanId())));
    }
    return new PageResultat<>(recues, offres.total());
  }

  public OffreRecue consulterRecue(Long clientId, Long demandeId, Long offreId) {
    Demande demande = demandeService.trouverSienne(clientId, demandeId);
    Offre offre = trouverOffreDeLaDemande(demandeId, offreId);
    Map<Long, ArtisanPublic> artisans = artisansDe(List.of(offre), demande.getSpecialiteId());
    return new OffreRecue(offre, artisans.get(offre.getArtisanId()));
  }

  private Map<Long, ArtisanPublic> artisansDe(List<Offre> offres, Long specialiteId) {
    List<Long> profilIds = new ArrayList<>();
    for (Offre offre : offres) {
      profilIds.add(offre.getArtisanId());
    }
    Map<Long, ArtisanPublic> parProfil = new HashMap<>();
    for (ArtisanPublic artisan :
        profilArtisanService.consulterArtisansPublics(profilIds, specialiteId)) {
      parProfil.put(artisan.profilId(), artisan);
    }
    return parProfil;
  }
}
