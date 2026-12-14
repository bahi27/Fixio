package fr.bahi27.application.mission;

import fr.bahi27.application.notification.NotificationService;
import fr.bahi27.application.request.OffreAcceptee;
import fr.bahi27.application.request.OffreClientService;
import fr.bahi27.application.user.AdresseComplete;
import fr.bahi27.application.user.AdresseService;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.mission.AdresseIntervention;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.mission.MissionRepository;
import java.time.Instant;

/** Cree la mission au moment ou le client accepte une offre. */
public class MissionService {

  private final MissionRepository missionRepository;
  private final OffreClientService offreClientService;
  private final AdresseService adresseService;
  private final Transaction transaction;
  private final NotificationService notificationService;

  public MissionService(
      MissionRepository missionRepository,
      OffreClientService offreClientService,
      AdresseService adresseService,
      Transaction transaction,
      NotificationService notificationService) {
    this.missionRepository = missionRepository;
    this.offreClientService = offreClientService;
    this.adresseService = adresseService;
    this.transaction = transaction;
    this.notificationService = notificationService;
  }

  /** L'artisan est prevenu par email une fois la mission enregistree. */
  public MissionCreee creerDepuisAcceptation(Long clientId, Long demandeId, Long offreId) {
    MissionCreee creee = transaction.executer(() -> creer(clientId, demandeId, offreId));
    notificationService.offreAcceptee(creee.offre().artisanId(), creee.mission().getId());
    return creee;
  }

  /**
   * Une seule transaction : si la mission ne peut pas etre creee, l'acceptation est annulee en
   * entier (offres et demande reprennent leur etat).
   */
  private MissionCreee creer(Long clientId, Long demandeId, Long offreId) {
    OffreAcceptee acceptee = offreClientService.accepter(clientId, demandeId, offreId);
    AdresseComplete adresse = adresseService.trouverAdresseComplete(clientId, acceptee.adresseId());
    Mission mission =
        new Mission(
            offreId, acceptee.prixCentimes(), versAdresseIntervention(adresse), Instant.now());
    return new MissionCreee(acceptee, missionRepository.sauvegarder(mission));
  }

  private static AdresseIntervention versAdresseIntervention(AdresseComplete adresse) {
    return new AdresseIntervention(
        adresse.rue(), adresse.codePostal(), adresse.ville(), adresse.pays());
  }
}
