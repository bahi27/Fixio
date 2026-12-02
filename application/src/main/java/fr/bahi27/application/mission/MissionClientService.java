package fr.bahi27.application.mission;

import fr.bahi27.application.request.Attribution;
import fr.bahi27.application.request.AttributionService;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.mission.MissionRepository;
import fr.bahi27.domain.mission.StatutMission;
import java.time.Instant;

/** Missions du client connecte : celles de ses propres demandes. */
public class MissionClientService {

  private final MissionRepository missionRepository;
  private final AttributionService attributionService;
  private final Transaction transaction;

  public MissionClientService(
      MissionRepository missionRepository,
      AttributionService attributionService,
      Transaction transaction) {
    this.missionRepository = missionRepository;
    this.attributionService = attributionService;
    this.transaction = transaction;
  }

  /** Une fois le travail commence, seul l'artisan peut encore annuler. */
  public Mission annuler(Long clientId, Long missionId) {
    return transaction.executer(
        () -> {
          MissionAttribuee sienne = trouverSienne(clientId, missionId);
          Mission mission = sienne.mission();
          if (mission.getStatut() != StatutMission.PLANIFIEE) {
            throw new RegleMetierException(
                "Vous ne pouvez annuler qu'une mission qui n'a pas commence");
          }
          Instant maintenant = Instant.now();
          mission.annuler(maintenant);
          Mission annulee = missionRepository.sauvegarder(mission);
          attributionService.annulerDemande(sienne.attribution().demandeId(), maintenant);
          return annulee;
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
