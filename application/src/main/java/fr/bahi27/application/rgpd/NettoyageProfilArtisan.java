package fr.bahi27.application.rgpd;

import fr.bahi27.domain.catalog.DocumentVerification;
import fr.bahi27.domain.catalog.DocumentVerificationRepository;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.OffreRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Profil d'un artisan qui supprime son compte : offres en attente retirees, texte des offres
 * efface, documents de verification supprimes, SIRET et nom effaces. Rend les cles des fichiers.
 */
public class NettoyageProfilArtisan {

  private final ProfilArtisanRepository profilArtisanRepository;
  private final OffreRepository offreRepository;
  private final DocumentVerificationRepository documentRepository;

  public NettoyageProfilArtisan(
      ProfilArtisanRepository profilArtisanRepository,
      OffreRepository offreRepository,
      DocumentVerificationRepository documentRepository) {
    this.profilArtisanRepository = profilArtisanRepository;
    this.offreRepository = offreRepository;
    this.documentRepository = documentRepository;
  }

  public List<String> anonymiser(Long utilisateurId, Instant maintenant) {
    return profilArtisanRepository
        .trouverParUtilisateur(utilisateurId)
        .map(profil -> anonymiser(profil, maintenant))
        .orElse(List.of());
  }

  private List<String> anonymiser(ProfilArtisan profil, Instant maintenant) {
    for (Offre offre :
        Pages.toutes(page -> offreRepository.trouverParArtisan(profil.getId(), page))) {
      if (offre.estEnAttente()) {
        offre.retirer(maintenant);
      }
      offre.anonymiser(maintenant);
      offreRepository.sauvegarder(offre);
    }
    profil.anonymiser(maintenant);
    profilArtisanRepository.sauvegarder(profil);
    return supprimerDocuments(profil.getId());
  }

  private List<String> supprimerDocuments(Long profilId) {
    List<String> cles = new ArrayList<>();
    for (DocumentVerification document : documentRepository.trouverParProfil(profilId)) {
      cles.add(document.getCleStockage());
      documentRepository.supprimer(document.getId());
    }
    return cles;
  }
}
