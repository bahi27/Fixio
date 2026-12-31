package fr.bahi27.persistence.request;

import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.DemandeRepository;
import fr.bahi27.domain.request.FiltreDemandes;
import fr.bahi27.domain.request.StatutDemande;
import fr.bahi27.persistence.common.FiltresJpa;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class DemandeRepositoryJpa implements DemandeRepository {

  /** Les plus recentes d'abord ; l'identifiant departage pour une pagination stable. */
  private static final Sort TRI = Sort.by(Sort.Order.desc("creeLe"), Sort.Order.desc("id"));

  private final DemandeSpringData springData;

  public DemandeRepositoryJpa(DemandeSpringData springData) {
    this.springData = springData;
  }

  @Override
  public Optional<Demande> trouverParId(Long id) {
    return springData.findById(id).map(DemandeMapper::versDomaine);
  }

  @Override
  public List<Demande> trouverParIds(Collection<Long> ids) {
    return springData.findAllById(ids).stream().map(DemandeMapper::versDomaine).toList();
  }

  @Override
  public PageResultat<Demande> trouverPubliees(
      List<Long> specialiteIds, Set<String> codesPostauxExclus, PageRequete page) {
    if (specialiteIds.isEmpty()) {
      return new PageResultat<>(List.of(), 0);
    }
    return versPageResultat(
        springData.findByStatutAndSpecialiteIdInAndCodePostalNotInAndMasqueeLeIsNull(
            StatutDemande.PUBLIEE.name(), specialiteIds, codesPostauxExclus, versPageable(page)));
  }

  @Override
  public PageResultat<Demande> trouverParClient(Long clientId, PageRequete page) {
    return versPageResultat(springData.findByClientId(clientId, versPageable(page)));
  }

  @Override
  public PageResultat<Demande> rechercher(FiltreDemandes filtre, PageRequete page) {
    Specification<DemandeEntity> criteres =
        FiltresJpa.<DemandeEntity>egal(
                "statut", filtre.statut() == null ? null : filtre.statut().name())
            .and(FiltresJpa.egal("specialiteId", filtre.specialiteId()))
            .and(FiltresJpa.egal("clientId", filtre.clientId()))
            .and(FiltresJpa.renseigne("masqueeLe", filtre.masquee()));
    return versPageResultat(springData.findAll(criteres, versPageable(page)));
  }

  @Override
  public List<Long> trouverIdsAExpirer(Instant maintenant, Instant inchangeeDepuis, int limite) {
    return springData.findIdsAExpirer(maintenant, inchangeeDepuis, PageRequest.of(0, limite));
  }

  @Override
  public long compterOuvertes(Long clientId) {
    return springData.countByClientIdAndStatutIn(
        clientId, List.of(StatutDemande.BROUILLON.name(), StatutDemande.PUBLIEE.name()));
  }

  /**
   * Une demande existante est relue puis mise a jour : dans la transaction du cas d'usage, c'est
   * l'entite chargee au debut, avec sa version d'origine, qui est enregistree.
   */
  @Override
  @Transactional
  public Demande sauvegarder(Demande demande) {
    DemandeEntity aEnregistrer = DemandeMapper.versEntite(demande);
    if (demande.getId() != null) {
      DemandeEntity existante = springData.findById(demande.getId()).orElseThrow();
      existante.copierDepuis(aEnregistrer);
      aEnregistrer = existante;
    }
    try {
      return DemandeMapper.versDomaine(springData.saveAndFlush(aEnregistrer));
    } catch (OptimisticLockingFailureException conflit) {
      throw new ConflitDeConcurrenceException(
          "La demande a ete modifiee par une autre operation, veuillez reessayer");
    }
  }

  private static PageRequest versPageable(PageRequete page) {
    return PageRequest.of(page.numero(), page.taille(), TRI);
  }

  private static PageResultat<Demande> versPageResultat(Page<DemandeEntity> page) {
    return new PageResultat<>(
        page.getContent().stream().map(DemandeMapper::versDomaine).toList(),
        page.getTotalElements());
  }
}
