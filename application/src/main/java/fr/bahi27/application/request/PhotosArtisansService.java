package fr.bahi27.application.request;

import fr.bahi27.application.user.PhotoProfilService;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.user.PhotoProfil;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Le client voit la photo des artisans dont il a recu une offre ; 404 pour toute autre. */
public class PhotosArtisansService {

  private final OffreClientService offres;
  private final ProfilArtisanRepository profils;
  private final UtilisateurRepository utilisateurs;
  private final PhotoProfilService photos;

  public PhotosArtisansService(
      OffreClientService offres,
      ProfilArtisanRepository profils,
      UtilisateurRepository utilisateurs,
      PhotoProfilService photos) {
    this.offres = offres;
    this.profils = profils;
    this.utilisateurs = utilisateurs;
    this.photos = photos;
  }

  public FichierTelecharge lire(Long clientId, Long demandeId, Long offreId) {
    Long profilId = offres.consulterRecue(clientId, demandeId, offreId).offre().getArtisanId();
    return profils
        .trouverParId(profilId)
        .map(profil -> photos.lire(profil.getUtilisateurId()))
        .orElseThrow(PhotoProfilService::introuvable);
  }

  /** Version de la photo de chaque artisan qui en a une, par identifiant de profil. */
  public Map<Long, String> versions(Collection<Long> profilIds) {
    List<ProfilArtisan> lus = profils.trouverParIds(List.copyOf(profilIds));
    Map<Long, String> parUtilisateur =
        utilisateurs
            .trouverParIds(lus.stream().map(ProfilArtisan::getUtilisateurId).toList())
            .stream()
            .filter(utilisateur -> utilisateur.getPhoto().isPresent())
            .collect(
                Collectors.toMap(
                    Utilisateur::getId, u -> u.getPhoto().map(PhotoProfil::version).orElseThrow()));
    Map<Long, String> versions = new HashMap<>();
    for (ProfilArtisan profil : lus) {
      versions.computeIfAbsent(profil.getId(), id -> parUtilisateur.get(profil.getUtilisateurId()));
    }
    return versions;
  }
}
