package fr.bahi27.persistence.payment;

import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.EtatCompteVersement;
import fr.bahi27.domain.payment.StatutTransfert;
import fr.bahi27.domain.payment.TransfertArtisan;
import fr.bahi27.domain.payment.TransfertArtisanRepository;
import fr.bahi27.persistence.common.FiltresJpa;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class TransfertArtisanRepositoryJpa implements TransfertArtisanRepository {

  static final String DEJA_PREVU = "Un versement existe deja pour cette mission";
  private static final Set<String> UNICITES =
      Set.of("uk_transfert_mission", "uk_transfert_paiement");
  private static final Sort TRI = Sort.by(Sort.Order.desc("creeLe"), Sort.Order.desc("id"));

  private final TransfertArtisanSpringData springData;

  public TransfertArtisanRepositoryJpa(TransfertArtisanSpringData springData) {
    this.springData = springData;
  }

  /** Une tentative et une action simultanees sur le meme transfert : la seconde recoit un 409. */
  @Override
  @Transactional
  public TransfertArtisan sauvegarder(TransfertArtisan transfert) {
    TransfertArtisanEntity entite = aEnregistrer(transfert);
    try {
      return springData.saveAndFlush(entite).versDomaine();
    } catch (OptimisticLockingFailureException conflit) {
      throw new ConflitDeConcurrenceException(
          "Le versement a ete modifie par une autre operation, veuillez reessayer");
    } catch (DataIntegrityViolationException violation) {
      if (violation.getCause() instanceof ConstraintViolationException contrainte
          && UNICITES.contains(String.valueOf(contrainte.getConstraintName()).toLowerCase())) {
        throw new RegleMetierException(DEJA_PREVU);
      }
      throw violation;
    }
  }

  private TransfertArtisanEntity aEnregistrer(TransfertArtisan transfert) {
    if (transfert.getId() == null) {
      return TransfertArtisanEntity.depuis(transfert);
    }
    TransfertArtisanEntity existante = springData.findById(transfert.getId()).orElseThrow();
    existante.copierDepuis(transfert);
    return existante;
  }

  @Override
  public Optional<TransfertArtisan> trouverParId(Long id) {
    return springData.findById(id).map(TransfertArtisanEntity::versDomaine);
  }

  @Override
  public Optional<TransfertArtisan> trouverParPaiement(Long paiementId) {
    return springData.findByPaiementId(paiementId).map(TransfertArtisanEntity::versDomaine);
  }

  @Override
  public Optional<TransfertArtisan> trouverParTransfertExterne(String transfertExterne) {
    return springData
        .findByTransfertExterne(transfertExterne)
        .map(TransfertArtisanEntity::versDomaine);
  }

  @Override
  public PageResultat<TransfertArtisan> trouverParArtisan(Long profilArtisanId, PageRequete page) {
    return versPage(springData.findByProfilArtisanId(profilArtisanId, pagination(page)));
  }

  @Override
  public PageResultat<TransfertArtisan> trouver(StatutTransfert statut, PageRequete page) {
    return versPage(
        springData.findAll(
            FiltresJpa.<TransfertArtisanEntity>egal("statut", statut), pagination(page)));
  }

  @Override
  public List<Long> trouverIdsAReprendre(int tentativesMax, Instant enCoursAvant, int limite) {
    return springData.trouverIdsAReprendre(
        StatutTransfert.A_RELANCER,
        StatutTransfert.EN_COURS,
        StatutTransfert.EN_ATTENTE_COMPTE,
        EtatCompteVersement.ACTIF,
        tentativesMax,
        enCoursAvant,
        PageRequest.of(0, limite));
  }

  private static PageRequest pagination(PageRequete page) {
    return PageRequest.of(page.numero(), page.taille(), TRI);
  }

  private static PageResultat<TransfertArtisan> versPage(Page<TransfertArtisanEntity> trouves) {
    return new PageResultat<>(
        trouves.getContent().stream().map(TransfertArtisanEntity::versDomaine).toList(),
        trouves.getTotalElements());
  }
}
