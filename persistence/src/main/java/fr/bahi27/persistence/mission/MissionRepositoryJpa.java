package fr.bahi27.persistence.mission;

import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.mission.FiltreMissions;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.mission.MissionRepository;
import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.persistence.common.FiltresJpa;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class MissionRepositoryJpa implements MissionRepository {

  private static final String UNICITE_OFFRE = "uk_mission_offre";

  /** Les plus recentes d'abord ; l'identifiant departage pour une pagination stable. */
  private static final Sort TRI = Sort.by(Sort.Order.desc("creeLe"), Sort.Order.desc("id"));

  private final MissionSpringData springData;

  public MissionRepositoryJpa(MissionSpringData springData) {
    this.springData = springData;
  }

  @Override
  public Optional<Mission> trouverParId(Long id) {
    return springData.findById(id).map(MissionMapper::versDomaine);
  }

  @Override
  public List<Mission> trouverParIds(Collection<Long> ids) {
    return springData.findAllById(ids).stream().map(MissionMapper::versDomaine).toList();
  }

  @Override
  public Optional<Mission> trouverParOffre(Long offreId) {
    return springData.findByOffreId(offreId).map(MissionMapper::versDomaine);
  }

  @Override
  public List<Mission> trouverParOffres(Collection<Long> offreIds) {
    return springData.findByOffreIdIn(offreIds).stream().map(MissionMapper::versDomaine).toList();
  }

  @Override
  public PageResultat<Mission> trouverParUtilisateur(
      Long utilisateurId, StatutMission statut, PageRequete page) {
    return versPage(
        springData.trouverParUtilisateur(
            utilisateurId,
            statut == null ? null : statut.name(),
            PageRequest.of(page.numero(), page.taille(), TRI)));
  }

  @Override
  public PageResultat<Mission> rechercher(FiltreMissions filtre, PageRequete page) {
    Specification<MissionEntity> criteres =
        FiltresJpa.<MissionEntity>egal(
                "statut", filtre.statut() == null ? null : filtre.statut().name())
            .and(FiltresJpa.egal("offreId", filtre.offreId()));
    return versPage(
        springData.findAll(criteres, PageRequest.of(page.numero(), page.taille(), TRI)));
  }

  private static PageResultat<Mission> versPage(Page<MissionEntity> trouvees) {
    return new PageResultat<>(
        trouvees.getContent().stream().map(MissionMapper::versDomaine).toList(),
        trouvees.getTotalElements());
  }

  /** Meme principe que pour la demande : l'entite chargee au debut garde sa version d'origine. */
  @Override
  @Transactional
  public Mission sauvegarder(Mission mission) {
    MissionEntity aEnregistrer = MissionMapper.versEntite(mission);
    if (mission.getId() != null) {
      MissionEntity existante = springData.findById(mission.getId()).orElseThrow();
      existante.copierDepuis(aEnregistrer);
      aEnregistrer = existante;
    }
    try {
      return MissionMapper.versDomaine(springData.saveAndFlush(aEnregistrer));
    } catch (OptimisticLockingFailureException conflit) {
      throw new ConflitDeConcurrenceException(
          "La mission a ete modifiee par une autre operation, veuillez reessayer");
    } catch (DataIntegrityViolationException violation) {
      if (violation.getCause() instanceof ConstraintViolationException contrainte
          && UNICITE_OFFRE.equalsIgnoreCase(contrainte.getConstraintName())) {
        throw new RegleMetierException("Une mission existe deja pour cette offre");
      }
      throw violation;
    }
  }
}
