package fr.bahi27.persistence.payment;

import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.payment.CompteVersement;
import fr.bahi27.domain.payment.CompteVersementRepository;
import fr.bahi27.domain.payment.EtatCompteVersement;
import fr.bahi27.persistence.common.FiltresJpa;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class CompteVersementRepositoryJpa implements CompteVersementRepository {

  static final String CONFLIT =
      "Le compte de versement a ete modifie par une autre operation, veuillez reessayer";
  private static final Sort TRI = Sort.by(Sort.Order.desc("creeLe"), Sort.Order.desc("id"));

  private final CompteVersementSpringData springData;

  public CompteVersementRepositoryJpa(CompteVersementSpringData springData) {
    this.springData = springData;
  }

  /** Deux creations simultanees pour le meme artisan : la seconde recoit un 409. */
  @Override
  @Transactional
  public CompteVersement sauvegarder(CompteVersement compte) {
    CompteVersementEntity entite = aEnregistrer(compte);
    try {
      return springData.saveAndFlush(entite).versDomaine();
    } catch (OptimisticLockingFailureException | DataIntegrityViolationException conflit) {
      throw new ConflitDeConcurrenceException(CONFLIT);
    }
  }

  private CompteVersementEntity aEnregistrer(CompteVersement compte) {
    if (compte.getId() == null) {
      return CompteVersementEntity.depuis(compte);
    }
    CompteVersementEntity existante = springData.findById(compte.getId()).orElseThrow();
    existante.copierDepuis(compte);
    return existante;
  }

  @Override
  public Optional<CompteVersement> trouverParProfilArtisan(Long profilArtisanId) {
    return springData
        .findByProfilArtisanId(profilArtisanId)
        .map(CompteVersementEntity::versDomaine);
  }

  @Override
  public Optional<CompteVersement> trouverParCompteExterne(String compteExterne) {
    return springData.findByCompteExterne(compteExterne).map(CompteVersementEntity::versDomaine);
  }

  @Override
  public PageResultat<CompteVersement> trouver(EtatCompteVersement etat, PageRequete page) {
    Page<CompteVersementEntity> trouves =
        springData.findAll(
            FiltresJpa.<CompteVersementEntity>egal("etat", etat),
            PageRequest.of(page.numero(), page.taille(), TRI));
    return new PageResultat<>(
        trouves.getContent().stream().map(CompteVersementEntity::versDomaine).toList(),
        trouves.getTotalElements());
  }
}
