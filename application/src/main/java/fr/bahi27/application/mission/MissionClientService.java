package fr.bahi27.application.mission;

import fr.bahi27.application.catalog.ArtisanRetenu;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.notification.NotificationService;
import fr.bahi27.application.request.Attribution;
import fr.bahi27.application.request.AttributionService;
import fr.bahi27.application.user.ProfilService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.mission.MissionRepository;
import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.domain.notification.TypeNotification;
import java.time.Instant;

/** Missions du client connecte : celles de ses propres demandes. */
public class MissionClientService {

  private final MissionRepository missionRepository;
  private final AttributionService attributionService;
  private final ProfilArtisanService profilArtisanService;
  private final ProfilService profilService;
  private final Transaction transaction;
  private final NotificationService notifications;
  private final ReglesPaiement reglesPaiement;

  public MissionClientService(
      MissionRepository missionRepository,
      AttributionService attributionService,
      ProfilArtisanService profilArtisanService,
      ProfilService profilService,
      Transaction transaction,
      NotificationService notifications,
      ReglesPaiement reglesPaiement) {
    this.missionRepository = missionRepository;
    this.attributionService = attributionService;
    this.profilArtisanService = profilArtisanService;
    this.profilService = profilService;
    this.transaction = transaction;
    this.notifications = notifications;
    this.reglesPaiement = reglesPaiement;
  }

  /** statut nul : toutes ses missions. */
  public PageResultat<Mission> listerSiennes(
      Long clientId, StatutMission statut, PageRequete page) {
    return missionRepository.trouverParUtilisateur(clientId, statut, page);
  }

  /** Le telephone de l'artisan n'est lu que tant que la mission peut encore evoluer. */
  public MissionPourClient consulterSienne(Long clientId, Long missionId) {
    MissionAttribuee sienne = trouverSienne(clientId, missionId);
    Attribution attribution = sienne.attribution();
    ArtisanRetenu artisan = profilArtisanService.consulterRetenu(attribution.artisanId());
    String telephone =
        sienne.mission().estActive()
            ? profilService.consulterContact(artisan.utilisateurId()).telephone()
            : null;
    return new MissionPourClient(
        sienne.mission(),
        attribution.demandeId(),
        attribution.titreDemande(),
        artisan.nomAffichage(),
        telephone,
        artisan.moyensPaiement());
  }

  /** Une fois le travail commence, seul l'artisan peut encore annuler ; il est prevenu apres. */
  public Mission annuler(Long clientId, Long missionId) {
    MissionAttribuee annulee = transaction.executer(() -> annulerSienne(clientId, missionId));
    notifications.missionModifieePourArtisan(
        annulee.attribution().artisanId(), TypeNotification.MISSION_ANNULEE, missionId);
    reglesPaiement.apresAnnulation(missionId);
    return annulee.mission();
  }

  private MissionAttribuee annulerSienne(Long clientId, Long missionId) {
    MissionAttribuee sienne = trouverSienne(clientId, missionId);
    Mission mission = sienne.mission();
    if (mission.getStatut() != StatutMission.PLANIFIEE) {
      throw new RegleMetierException("Vous ne pouvez annuler qu'une mission qui n'a pas commence");
    }
    Instant maintenant = Instant.now();
    mission.annuler(maintenant);
    attributionService.annulerDemande(sienne.attribution().demandeId(), maintenant);
    return new MissionAttribuee(missionRepository.sauvegarder(mission), sienne.attribution());
  }

  /** Paiement direct : le client dit s'il a paye l'artisan. L'artisan n'est pas notifie. */
  public Mission declarerPaiementEnvoye(Long clientId, Long missionId, boolean envoye) {
    return transaction.executer(
        () -> {
          Mission mission = trouverSienne(clientId, missionId).mission();
          mission.declarerPaiementEnvoye(envoye, Instant.now());
          return missionRepository.sauvegarder(mission);
        });
  }

  /** Mission absente ou d'un autre client : meme reponse, son existence n'est pas revelee. */
  private MissionAttribuee trouverSienne(Long clientId, Long missionId) {
    Mission mission =
        missionRepository.trouverParId(missionId).orElseThrow(MissionClientService::introuvable);
    Attribution attribution = attributionService.consulter(mission.getOffreId());
    if (!attribution.clientId().equals(clientId)) {
      throw introuvable();
    }
    return new MissionAttribuee(mission, attribution);
  }

  private static RessourceIntrouvableException introuvable() {
    return new RessourceIntrouvableException("Mission introuvable");
  }
}
