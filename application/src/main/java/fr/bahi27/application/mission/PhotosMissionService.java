package fr.bahi27.application.mission;

import fr.bahi27.application.request.AttributionService;
import fr.bahi27.application.request.FichierTelecharge;
import fr.bahi27.application.request.PhotosArtisansService;
import fr.bahi27.application.user.PhotoProfilService;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.user.PhotoProfil;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.util.List;
import java.util.Optional;

/** Photos des deux participants d'une mission. L'artisan ne voit que le client de la sienne. */
public class PhotosMissionService {

  private final MissionArtisanService missions;
  private final AttributionService attributions;
  private final PhotosArtisansService artisans;
  private final UtilisateurRepository utilisateurs;
  private final PhotoProfilService photos;

  public PhotosMissionService(
      MissionArtisanService missions,
      AttributionService attributions,
      PhotosArtisansService artisans,
      UtilisateurRepository utilisateurs,
      PhotoProfilService photos) {
    this.missions = missions;
    this.attributions = attributions;
    this.artisans = artisans;
    this.utilisateurs = utilisateurs;
    this.photos = photos;
  }

  public FichierTelecharge lireCelleDuClient(Long artisanUtilisateurId, Long missionId) {
    Mission sienne = missions.consulterSienne(artisanUtilisateurId, missionId).mission();
    return photos.lire(attributions.consulter(sienne.getOffreId()).clientId());
  }

  public Optional<String> versionDeLArtisan(Mission mission) {
    Long profilId = attributions.consulter(mission.getOffreId()).artisanId();
    return Optional.ofNullable(artisans.versions(List.of(profilId)).get(profilId));
  }

  public Optional<String> versionDuClient(Mission mission) {
    return utilisateurs
        .trouverParId(attributions.consulter(mission.getOffreId()).clientId())
        .flatMap(Utilisateur::getPhoto)
        .map(PhotoProfil::version);
  }
}
