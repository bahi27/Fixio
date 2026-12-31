package fr.bahi27.application.request;

import fr.bahi27.application.catalog.HabilitationArtisan;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.domain.common.AccesInterditException;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.request.AccesArtisan;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.DemandeRepository;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.OffreRepository;
import fr.bahi27.domain.request.StatutOffre;

/** Demandes vues par un artisan : jamais l'identite ni l'adresse complete du client. */
public class DemandeArtisanService {

  private final DemandeRepository demandeRepository;
  private final OffreRepository offreRepository;
  private final ProfilArtisanService profilArtisanService;

  public DemandeArtisanService(
      DemandeRepository demandeRepository,
      OffreRepository offreRepository,
      ProfilArtisanService profilArtisanService) {
    this.demandeRepository = demandeRepository;
    this.offreRepository = offreRepository;
    this.profilArtisanService = profilArtisanService;
  }

  /**
   * Demandes publiees de ses specialites, a moins de 100 km ; un artisan non verifie n'y a pas
   * acces (403).
   */
  public PageResultat<Demande> listerPubliees(Long artisanUtilisateurId, PageRequete page) {
    HabilitationArtisan habilitation = habilitationVerifiee(artisanUtilisateurId);
    return demandeRepository.trouverPubliees(
        habilitation.specialiteIds(), habilitation.codesPostauxTropLoin(), page);
  }

  /** Demande hors de sa portee : meme reponse qu'une demande qui n'existe pas. */
  public Demande consulter(Long artisanUtilisateurId, Long demandeId) {
    Demande demande =
        demandeRepository
            .trouverParId(demandeId)
            .orElseThrow(() -> new RessourceIntrouvableException("Demande introuvable"));
    if (!accesArtisan(artisanUtilisateurId, demandeId).peutConsulter(demande)) {
      throw new RessourceIntrouvableException("Demande introuvable");
    }
    return demande;
  }

  HabilitationArtisan habilitation(Long artisanUtilisateurId) {
    return profilArtisanService.consulterHabilitation(artisanUtilisateurId);
  }

  HabilitationArtisan habilitationVerifiee(Long artisanUtilisateurId) {
    HabilitationArtisan habilitation = habilitation(artisanUtilisateurId);
    if (!habilitation.verifie()) {
      throw new AccesInterditException("Profil artisan non verifie");
    }
    return habilitation;
  }

  AccesArtisan accesArtisan(Long artisanUtilisateurId, Long demandeId) {
    HabilitationArtisan habilitation = habilitation(artisanUtilisateurId);
    return new AccesArtisan(
        habilitation.verifie(),
        habilitation.specialiteIds(),
        habilitation.codesPostauxTropLoin(),
        aEteRetenu(habilitation.profilId(), demandeId));
  }

  private boolean aEteRetenu(Long profilId, Long demandeId) {
    if (profilId == null) {
      return false;
    }
    for (Offre offre : offreRepository.trouverParDemande(demandeId)) {
      if (offre.getStatut() == StatutOffre.ACCEPTEE && offre.getArtisanId().equals(profilId)) {
        return true;
      }
    }
    return false;
  }
}
