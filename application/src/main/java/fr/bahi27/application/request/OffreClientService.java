package fr.bahi27.application.request;

import fr.bahi27.application.catalog.ArtisanPublic;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.OffreRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Offres recues par le client connecte, uniquement sur ses propres demandes. */
public class OffreClientService {

  private final DemandeService demandeService;
  private final OffreRepository offreRepository;
  private final ProfilArtisanService profilArtisanService;

  public OffreClientService(
      DemandeService demandeService,
      OffreRepository offreRepository,
      ProfilArtisanService profilArtisanService) {
    this.demandeService = demandeService;
    this.offreRepository = offreRepository;
    this.profilArtisanService = profilArtisanService;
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
