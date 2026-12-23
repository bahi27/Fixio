package fr.bahi27.persistence.payment;

import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.payment.PaiementEnTrop;
import fr.bahi27.domain.payment.PaiementEnTropRepository;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class PaiementEnTropRepositoryJpa implements PaiementEnTropRepository {

  static final String CONFLIT =
      "Le paiement en trop a ete modifie par une autre operation, veuillez reessayer";
  private static final Sort TRI = Sort.by(Sort.Order.desc("creeLe"), Sort.Order.desc("id"));

  private final PaiementEnTropSpringData springData;

  public PaiementEnTropRepositoryJpa(PaiementEnTropSpringData springData) {
    this.springData = springData;
  }

  /** Le meme paiement releve deux fois en meme temps : le second recoit un 409. */
  @Override
  @Transactional
  public PaiementEnTrop sauvegarder(PaiementEnTrop enTrop) {
    PaiementEnTropEntity entite = aEnregistrer(enTrop);
    try {
      return springData.saveAndFlush(entite).versDomaine();
    } catch (OptimisticLockingFailureException | DataIntegrityViolationException conflit) {
      throw new ConflitDeConcurrenceException(CONFLIT);
    }
  }

  private PaiementEnTropEntity aEnregistrer(PaiementEnTrop enTrop) {
    if (enTrop.getId() == null) {
      return PaiementEnTropEntity.depuis(enTrop);
    }
    PaiementEnTropEntity existante = springData.findById(enTrop.getId()).orElseThrow();
    existante.copierDepuis(enTrop);
    return existante;
  }

  @Override
  public Optional<PaiementEnTrop> trouverParId(Long id) {
    return springData.findById(id).map(PaiementEnTropEntity::versDomaine);
  }

  @Override
  public Optional<PaiementEnTrop> trouverParPaiementExterne(String paiementExterne) {
    return springData.findByPaiementExterne(paiementExterne).map(PaiementEnTropEntity::versDomaine);
  }

  @Override
  public PageResultat<PaiementEnTrop> trouver(PageRequete page) {
    Page<PaiementEnTropEntity> trouves =
        springData.findAll(PageRequest.of(page.numero(), page.taille(), TRI));
    return new PageResultat<>(
        trouves.getContent().stream().map(PaiementEnTropEntity::versDomaine).toList(),
        trouves.getTotalElements());
  }
}
