package fr.bahi27.persistence.mission;

import fr.bahi27.domain.mission.AdresseIntervention;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.mission.StatutMission;

/** Conversion ecrite a la main entre l'entite JPA et l'objet du domaine. */
final class MissionMapper {

  private MissionMapper() {}

  static Mission versDomaine(MissionEntity entity) {
    return new Mission(
        entity.getId(),
        entity.getOffreId(),
        entity.getPrixFinalCentimes(),
        new AdresseIntervention(
            entity.getRue(), entity.getCodePostal(), entity.getVille(), entity.getPays()),
        entity.getDatePlanifiee(),
        entity.getDateDebut(),
        entity.getDateFin(),
        StatutMission.valueOf(entity.getStatut()),
        entity.getCreeLe(),
        entity.getModifieLe(),
        entity.getMotifAnnulation());
  }

  static MissionEntity versEntite(Mission mission) {
    MissionEntity entite = nouvelleEntite(mission);
    entite.definirMotifAnnulation(mission.getMotifAnnulation());
    return entite;
  }

  private static MissionEntity nouvelleEntite(Mission mission) {
    AdresseIntervention adresse = mission.getAdresse();
    return new MissionEntity(
        mission.getId(),
        mission.getOffreId(),
        mission.getPrixFinalCentimes(),
        adresse.rue(),
        adresse.codePostal(),
        adresse.ville(),
        adresse.pays(),
        mission.getDatePlanifiee(),
        mission.getDateDebut(),
        mission.getDateFin(),
        mission.getStatut().name(),
        mission.getCreeLe(),
        mission.getModifieLe());
  }
}
