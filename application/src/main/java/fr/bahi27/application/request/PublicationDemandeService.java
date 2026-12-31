package fr.bahi27.application.request;

import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.notification.NotificationService;
import fr.bahi27.domain.request.Demande;
import java.util.List;

/** Publie une demande, puis previent les artisans de ce metier a moins de 100 km. */
public class PublicationDemandeService {

  private final DemandeService demandeService;
  private final ProfilArtisanService profilArtisanService;
  private final NotificationService notificationService;

  public PublicationDemandeService(
      DemandeService demandeService,
      ProfilArtisanService profilArtisanService,
      NotificationService notificationService) {
    this.demandeService = demandeService;
    this.profilArtisanService = profilArtisanService;
    this.notificationService = notificationService;
  }

  public Demande publier(Long clientId, Long demandeId) {
    Demande demande = demandeService.publier(clientId, demandeId);
    List<Long> artisans =
        profilArtisanService.artisansAPrevenir(demande.getSpecialiteId(), demande.getCodePostal());
    notificationService.nouvelleDemande(artisans, demandeId);
    return demande;
  }
}
