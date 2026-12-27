package fr.bahi27.application.mission;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.mission.FiltreMissions;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.mission.MissionRepository;
import fr.bahi27.domain.mission.StatutMission;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiPredicate;

/** Depot en memoire : rend des copies, et applique l'unicite d'une mission par offre. */
public class FakeMissionRepository implements MissionRepository {

  private final Map<Long, Mission> missions = new LinkedHashMap<>();
  private final BiPredicate<Long, Long> participe;
  private long prochainId = 1;

  /** participe remplace la jointure SQL : (offreId, utilisateurId) -> client ou artisan. */
  public FakeMissionRepository(BiPredicate<Long, Long> participe) {
    this.participe = participe;
  }

  @Override
  public Optional<Mission> trouverParId(Long id) {
    return Optional.ofNullable(missions.get(id)).map(m -> copier(m, m.getId()));
  }

  @Override
  public Optional<Mission> trouverParOffre(Long offreId) {
    return missions.values().stream()
        .filter(mission -> mission.getOffreId().equals(offreId))
        .findFirst()
        .map(m -> copier(m, m.getId()));
  }

  @Override
  public PageResultat<Mission> trouverParUtilisateur(
      Long utilisateurId, StatutMission statut, PageRequete page) {
    List<Mission> trouvees = new ArrayList<>();
    for (Mission mission : missions.values()) {
      if (participe.test(mission.getOffreId(), utilisateurId)
          && (statut == null || mission.getStatut() == statut)) {
        trouvees.addFirst(copier(mission, mission.getId()));
      }
    }
    int debut = Math.min(page.numero() * page.taille(), trouvees.size());
    int fin = Math.min(debut + page.taille(), trouvees.size());
    return new PageResultat<>(trouvees.subList(debut, fin), trouvees.size());
  }

  @Override
  public PageResultat<Mission> rechercher(FiltreMissions filtre, PageRequete page) {
    List<Mission> trouvees =
        missions.values().stream()
            .filter(m -> filtre.statut() == null || m.getStatut() == filtre.statut())
            .filter(m -> filtre.offreId() == null || m.getOffreId().equals(filtre.offreId()))
            .map(m -> copier(m, m.getId()))
            .toList()
            .reversed();
    int debut = Math.min(page.numero() * page.taille(), trouvees.size());
    int fin = Math.min(debut + page.taille(), trouvees.size());
    return new PageResultat<>(trouvees.subList(debut, fin), trouvees.size());
  }

  @Override
  public Mission sauvegarder(Mission mission) {
    if (mission.getId() == null && trouverParOffre(mission.getOffreId()).isPresent()) {
      throw new RegleMetierException("Une mission existe deja pour cette offre");
    }
    Long id = mission.getId() == null ? prochainId++ : mission.getId();
    missions.put(id, copier(mission, id));
    return copier(mission, id);
  }

  private static Mission copier(Mission mission, Long id) {
    Mission copie =
        new Mission(
            id,
            mission.getOffreId(),
            mission.getPrixFinalCentimes(),
            mission.getAdresse(),
            mission.getDatePlanifiee(),
            mission.getDateDebut(),
            mission.getDateFin(),
            mission.getStatut(),
            mission.getCreeLe(),
            mission.getModifieLe(),
            mission.getMotifAnnulation());
    if (mission.getPaiementEnvoyeLe() != null) {
      copie.declarerPaiementEnvoye(true, mission.getPaiementEnvoyeLe());
    }
    if (mission.getPaiementRecuLe() != null) {
      copie.declarerPaiementRecu(true, mission.getPaiementRecuLe());
    }
    return copie;
  }
}
