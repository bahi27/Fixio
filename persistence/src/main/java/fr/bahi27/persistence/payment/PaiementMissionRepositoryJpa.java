package fr.bahi27.persistence.payment;

import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.FiltrePaiements;
import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.PaiementMissionRepository;
import fr.bahi27.persistence.common.FiltresJpa;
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
public class PaiementMissionRepositoryJpa implements PaiementMissionRepository {

  static final String DEJA_DEMANDE = "Un paiement existe deja pour cette mission";
  private static final String UNICITE_MISSION = "uk_paiement_mission";
  private static final Sort TRI = Sort.by(Sort.Order.desc("creeLe"), Sort.Order.desc("id"));

  private final PaiementMissionSpringData springData;

  public PaiementMissionRepositoryJpa(PaiementMissionSpringData springData) {
    this.springData = springData;
  }

  /** Un webhook et une action simultanes sur le meme paiement : le second recoit un 409. */
  @Override
  @Transactional
  public PaiementMission sauvegarder(PaiementMission paiement) {
    PaiementMissionEntity entite = aEnregistrer(paiement);
    try {
      return springData.saveAndFlush(entite).versDomaine();
    } catch (OptimisticLockingFailureException conflit) {
      throw new ConflitDeConcurrenceException(
          "Le paiement a ete modifie par une autre operation, veuillez reessayer");
    } catch (DataIntegrityViolationException violation) {
      if (violation.getCause() instanceof ConstraintViolationException contrainte
          && UNICITE_MISSION.equalsIgnoreCase(contrainte.getConstraintName())) {
        throw new RegleMetierException(DEJA_DEMANDE);
      }
      throw violation;
    }
  }

  private PaiementMissionEntity aEnregistrer(PaiementMission paiement) {
    if (paiement.getId() == null) {
      return PaiementMissionEntity.depuis(paiement);
    }
    PaiementMissionEntity existante = springData.findById(paiement.getId()).orElseThrow();
    existante.copierDepuis(paiement);
    return existante;
  }

  @Override
  public Optional<PaiementMission> trouverParId(Long id) {
    return springData.findById(id).map(PaiementMissionEntity::versDomaine);
  }

  @Override
  public Optional<PaiementMission> trouverParMission(Long missionId) {
    return springData.findByMissionId(missionId).map(PaiementMissionEntity::versDomaine);
  }

  @Override
  public Optional<PaiementMission> trouverParPaiementExterne(String paiementExterne) {
    return springData
        .findByPaiementExterne(paiementExterne)
        .map(PaiementMissionEntity::versDomaine);
  }

  @Override
  public PageResultat<PaiementMission> trouverParArtisan(Long profilArtisanId, PageRequete page) {
    return versPage(springData.findByProfilArtisanId(profilArtisanId, pagination(page)));
  }

  @Override
  public PageResultat<PaiementMission> trouver(FiltrePaiements filtre, PageRequete page) {
    Specification<PaiementMissionEntity> criteres =
        FiltresJpa.<PaiementMissionEntity>egal("statut", filtre.statut())
            .and(FiltresJpa.renseigne("litigeLe", filtre.litige()));
    return versPage(springData.findAll(criteres, pagination(page)));
  }

  private static PageRequest pagination(PageRequete page) {
    return PageRequest.of(page.numero(), page.taille(), TRI);
  }

  private static PageResultat<PaiementMission> versPage(Page<PaiementMissionEntity> trouves) {
    return new PageResultat<>(
        trouves.getContent().stream().map(PaiementMissionEntity::versDomaine).toList(),
        trouves.getTotalElements());
  }
}
