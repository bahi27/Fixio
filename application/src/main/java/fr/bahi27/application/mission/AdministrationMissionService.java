package fr.bahi27.application.mission;

import fr.bahi27.application.notification.NotificationService;
import fr.bahi27.application.request.Attribution;
import fr.bahi27.application.request.AttributionService;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.mission.FiltreMissions;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.mission.MissionRepository;
import fr.bahi27.domain.notification.TypeNotification;
import java.time.Instant;

/**
 * ADMIN : liste des missions et annulation avec un motif. Comme une annulation par un participant,
 * la demande perd son artisan ; le motif est lu par le client et l'artisan et va au journal.
 */
public class AdministrationMissionService {

  private final MissionRepository missionRepository;
  private final AttributionService attributionService;
  private final Audit audit;
  private final Transaction transaction;
  private final NotificationService notifications;
  private final ReglesPaiement reglesPaiement;

  public AdministrationMissionService(
      MissionRepository missionRepository,
      AttributionService attributionService,
      Audit audit,
      Transaction transaction,
      NotificationService notifications,
      ReglesPaiement reglesPaiement) {
    this.missionRepository = missionRepository;
    this.attributionService = attributionService;
    this.audit = audit;
    this.transaction = transaction;
    this.notifications = notifications;
    this.reglesPaiement = reglesPaiement;
  }

  public PageResultat<Mission> lister(FiltreMissions filtre, PageRequete page) {
    FiltreMissions effectif = filtre == null ? FiltreMissions.aucun() : filtre;
    return transaction.executer(() -> missionRepository.rechercher(effectif, page));
  }

  /** Annulation avec motif ; le client et l'artisan sont prevenus apres la transaction. */
  public Mission annuler(Acteur administrateur, Long missionId, String motif) {
    MissionAttribuee annulee =
        transaction.executer(() -> annulerEtJournaliser(administrateur, missionId, motif));
    Attribution attribution = annulee.attribution();
    notifications.missionModifiee(
        attribution.clientId(), TypeNotification.MISSION_ANNULEE, missionId);
    notifications.missionModifieePourArtisan(
        attribution.artisanId(), TypeNotification.MISSION_ANNULEE, missionId);
    reglesPaiement.apresAnnulation(missionId);
    return annulee.mission();
  }

  private MissionAttribuee annulerEtJournaliser(
      Acteur administrateur, Long missionId, String motif) {
    Mission mission =
        missionRepository
            .trouverParId(missionId)
            .orElseThrow(() -> new RessourceIntrouvableException("Mission introuvable"));
    Instant maintenant = Instant.now();
    mission.annulerAvecMotif(motif, maintenant);
    Mission annulee = missionRepository.sauvegarder(mission);
    Attribution attribution = attributionService.consulter(mission.getOffreId());
    attributionService.annulerDemande(attribution.demandeId(), maintenant);
    audit.enregistrer(
        EvenementAudit.avecMotif(
            administrateur,
            ActionAudit.MISSION_ANNULEE,
            missionId,
            annulee.getMotifAnnulation(),
            maintenant));
    return new MissionAttribuee(annulee, attribution);
  }
}
