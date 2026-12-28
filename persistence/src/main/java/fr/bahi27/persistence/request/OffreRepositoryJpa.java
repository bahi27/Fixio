package fr.bahi27.persistence.request;

import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.request.FiltreOffres;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.OffreRepository;
import fr.bahi27.domain.request.StatutOffre;
import fr.bahi27.persistence.common.FiltresJpa;
import java.time.Instant;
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
public class OffreRepositoryJpa implements OffreRepository {

  private static final String UNICITE_DEMANDE_ARTISAN = "uk_offre_demande_artisan";

  /** Les plus recentes d'abord ; l'identifiant departage pour une pagination stable. */
  private static final Sort TRI = Sort.by(Sort.Order.desc("creeLe"), Sort.Order.desc("id"));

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

  @Override
  public List<Offre> trouverParDemandes(Collection<Long> demandeIds) {
    return springData.findByDemandeIdInOrderByCreeLeAscIdAsc(demandeIds).stream()
        .map(OffreMapper::versDomaine)
        .toList();
  }

  @Override
  public List<Offre> trouverParIds(Collection<Long> ids) {
    return springData.findAllById(ids).stream().map(OffreMapper::versDomaine).toList();
  }

  @Override
  public Optional<Offre> trouverParDemandeEtArtisan(Long demandeId, Long artisanId) {
    return springData
        .findByDemandeIdAndArtisanId(demandeId, artisanId)
        .map(OffreMapper::versDomaine);
  }

  @Override
  public PageResultat<Offre> trouverParDemande(Long demandeId, PageRequete page) {
    return versPageResultat(springData.findByDemandeId(demandeId, versPageable(page)));
  }

  @Override
  public PageResultat<Offre> trouverParArtisan(Long artisanId, PageRequete page) {
    return versPageResultat(springData.findByArtisanId(artisanId, versPageable(page)));
  }

  @Override
  public long compterEnAttente(Long artisanId) {
    return springData.countByArtisanIdAndStatut(artisanId, StatutOffre.EN_ATTENTE.name());
  }

  @Override
  public List<Offre> trouverEnAttenteExpirees(Instant maintenant, int limite) {
    PageRequest premiers = PageRequest.of(0, limite, Sort.by("dateExpiration", "id"));
    return springData
        .findByStatutAndDateExpirationLessThanEqual(
            StatutOffre.EN_ATTENTE.name(), maintenant, premiers)
        .stream()
        .map(OffreMapper::versDomaine)
        .toList();
  }

  @Override
  public PageResultat<Offre> rechercher(FiltreOffres filtre, PageRequete page) {
    Specification<OffreEntity> criteres =
        FiltresJpa.<OffreEntity>egal(
                "statut", filtre.statut() == null ? null : filtre.statut().name())
            .and(FiltresJpa.egal("demandeId", filtre.demandeId()))
            .and(FiltresJpa.egal("artisanId", filtre.artisanId()));
    return versPageResultat(springData.findAll(criteres, versPageable(page)));
  }

  private static PageRequest versPageable(PageRequete page) {
    return PageRequest.of(page.numero(), page.taille(), TRI);
  }

  private static PageResultat<Offre> versPageResultat(Page<OffreEntity> page) {
    return new PageResultat<>(
        page.getContent().stream().map(OffreMapper::versDomaine).toList(), page.getTotalElements());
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
    } catch (DataIntegrityViolationException violation) {
      if (violeLaContrainte(violation, UNICITE_DEMANDE_ARTISAN)) {
        throw new RegleMetierException("Vous avez deja fait une offre sur cette demande");
      }
      throw violation;
    }
  }

  /** Deux offres simultanees du meme artisan : seule la base peut trancher, par sa contrainte. */
  private static boolean violeLaContrainte(Throwable erreur, String contrainte) {
    Throwable cause = erreur;
    while (cause != null) {
      if (cause instanceof ConstraintViolationException violation
          && contrainte.equalsIgnoreCase(violation.getConstraintName())) {
        return true;
      }
      cause = cause.getCause();
    }
    return false;
  }
}
