package fr.bahi27.persistence.request;

import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.OffreRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class OffreRepositoryJpa implements OffreRepository {

  private final OffreSpringData springData;

  public OffreRepositoryJpa(OffreSpringData springData) {
    this.springData = springData;
  }

  @Override
  public Optional<Offre> trouverParId(Long id) {
    return springData.findById(id).map(OffreMapper::versDomaine);
  }

  /** Pour les traitements qui doivent toucher toutes les offres (acceptation, annulation). */
  @Override
  public List<Offre> trouverParDemande(Long demandeId) {
    return springData.findByDemandeIdOrderByCreeLeAscIdAsc(demandeId).stream()
        .map(OffreMapper::versDomaine)
        .toList();
  }

  /** Meme principe que pour la demande : l'entite chargee au debut garde sa version d'origine. */
  @Override
  @Transactional
  public Offre sauvegarder(Offre offre) {
    OffreEntity aEnregistrer = OffreMapper.versEntite(offre);
    if (offre.getId() != null) {
      OffreEntity existante = springData.findById(offre.getId()).orElseThrow();
      existante.copierDepuis(aEnregistrer);
      aEnregistrer = existante;
    }
    try {
      return OffreMapper.versDomaine(springData.saveAndFlush(aEnregistrer));
    } catch (OptimisticLockingFailureException conflit) {
      throw new ConflitDeConcurrenceException(
          "L'offre a ete modifiee par une autre operation, veuillez reessayer");
    }
  }
}
