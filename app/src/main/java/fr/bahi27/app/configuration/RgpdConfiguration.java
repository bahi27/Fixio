package fr.bahi27.app.configuration;

import fr.bahi27.application.rgpd.EchangesPersonnels;
import fr.bahi27.application.rgpd.ExportDonneesService;
import fr.bahi27.application.rgpd.NettoyageDemandesClient;
import fr.bahi27.application.rgpd.NettoyageMissions;
import fr.bahi27.application.rgpd.NettoyageProfilArtisan;
import fr.bahi27.application.rgpd.SuppressionCompteService;
import fr.bahi27.application.rgpd.SuppressionCompteService.ComptesEtJetons;
import fr.bahi27.application.rgpd.SuppressionCompteService.FichiersSupprimes;
import fr.bahi27.application.user.PhotoProfilService;
import fr.bahi27.domain.catalog.DocumentVerificationRepository;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.messaging.MessageMissionRepository;
import fr.bahi27.domain.mission.MissionRepository;
import fr.bahi27.domain.notification.NotificationRepository;
import fr.bahi27.domain.notification.PreferencesNotificationRepository;
import fr.bahi27.domain.request.DemandeRepository;
import fr.bahi27.domain.request.FileStorage;
import fr.bahi27.domain.request.OffreRepository;
import fr.bahi27.domain.request.PieceJointeRepository;
import fr.bahi27.domain.review.AvisRepository;
import fr.bahi27.domain.user.AdresseRepository;
import fr.bahi27.domain.user.JetonCourrielRepository;
import fr.bahi27.domain.user.JetonRepository;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import fr.bahi27.storage.request.LocalFileStorage;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Droits RGPD : export des donnees et suppression du compte. */
@Configuration
public class RgpdConfiguration {

  @Bean
  public ExportDonneesService exportDonneesService(
      UtilisateurRepository utilisateurs,
      PhotoProfilService photos,
      AdresseRepository adresses,
      ProfilArtisanRepository profils,
      DemandeRepository demandes,
      OffreRepository offres,
      MissionRepository missions,
      EchangesPersonnels echanges,
      Transaction transaction) {
    return new ExportDonneesService(
        utilisateurs, photos, adresses, profils, demandes, offres, missions, echanges, transaction);
  }

  @Bean
  public EchangesPersonnels echangesPersonnels(
      AvisRepository avis,
      MessageMissionRepository messages,
      NotificationRepository notifications,
      PreferencesNotificationRepository preferences) {
    return new EchangesPersonnels(avis, messages, notifications, preferences);
  }

  @Bean
  public SuppressionCompteService suppressionCompteService(
      UtilisateurRepository utilisateurs,
      PasswordHasher passwordHasher,
      ComptesEtJetons comptes,
      NettoyageMissions missions,
      NettoyageDemandesClient demandes,
      NettoyageProfilArtisan profils,
      EchangesPersonnels echanges,
      FichiersSupprimes fichiers,
      Audit audit,
      Transaction transaction) {
    return new SuppressionCompteService(
        utilisateurs,
        passwordHasher,
        comptes,
        missions,
        demandes,
        profils,
        echanges,
        fichiers,
        audit,
        transaction);
  }

  @Bean
  public ComptesEtJetons comptesEtJetons(
      UtilisateurRepository utilisateurs,
      AdresseRepository adresses,
      JetonRepository jetons,
      JetonCourrielRepository jetonsCourriel) {
    return new ComptesEtJetons(utilisateurs, adresses, jetons, jetonsCourriel);
  }

  @Bean
  public NettoyageMissions nettoyageMissions(MissionRepository missions) {
    return new NettoyageMissions(missions);
  }

  @Bean
  public NettoyageDemandesClient nettoyageDemandesClient(
      DemandeRepository demandes, OffreRepository offres, PieceJointeRepository pieces) {
    return new NettoyageDemandesClient(demandes, offres, pieces);
  }

  @Bean
  public NettoyageProfilArtisan nettoyageProfilArtisan(
      ProfilArtisanRepository profils,
      OffreRepository offres,
      DocumentVerificationRepository documents) {
    return new NettoyageProfilArtisan(profils, offres, documents);
  }

  /**
   * Photos des demandes dans le stockage public, documents et photos de profil dans leurs
   * sous-dossiers prives.
   */
  @Bean
  public FichiersSupprimes fichiersSupprimes(
      FileStorage fileStorage,
      @Value("${bahi27.verification.documents.dossier}") String dossierDocuments,
      @Value("${bahi27.profil.photos.dossier}") String dossierPhotos) {
    return new FichiersSupprimes(
        fileStorage,
        new LocalFileStorage(Path.of(dossierDocuments)),
        new LocalFileStorage(Path.of(dossierPhotos)));
  }
}
