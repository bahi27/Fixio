package fr.bahi27.persistence.review;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.review.Avis;
import fr.bahi27.domain.review.AvisRepository;
import fr.bahi27.domain.review.NoteArtisan;
import java.util.List;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class AvisRepositoryJpa implements AvisRepository {

  static final String DEJA_DONNE = "Vous avez deja donne votre avis sur cette mission";
  private static final String UNICITE_MISSION = "uk_avis_mission";
  private static final Sort TRI = Sort.by(Sort.Order.desc("creeLe"), Sort.Order.desc("id"));

  private final AvisSpringData springData;

  public AvisRepositoryJpa(AvisSpringData springData) {
    this.springData = springData;
  }

  /** Deux avis simultanes sur la meme mission : la contrainte de la base tranche (400). */
  @Override
  @Transactional
  public Avis sauvegarder(Avis avis) {
    try {
      return versDomaine(springData.saveAndFlush(versEntite(avis)));
    } catch (DataIntegrityViolationException violation) {
      if (violeUniciteMission(violation)) {
        throw new RegleMetierException(DEJA_DONNE);
      }
      throw violation;
    }
  }

  @Override
  public Optional<Avis> trouverParId(Long id) {
    return springData.findById(id).map(AvisRepositoryJpa::versDomaine);
  }

  @Override
  public Optional<Avis> trouverParMission(Long missionId) {
    return springData.findByMissionId(missionId).map(AvisRepositoryJpa::versDomaine);
  }

  @Override
  public PageResultat<Avis> trouverVisiblesParArtisan(Long profilArtisanId, PageRequete page) {
    return versPage(
        springData.findByProfilArtisanIdAndMasqueLeIsNull(profilArtisanId, pagination(page)));
  }

  @Override
  public PageResultat<Avis> trouverTous(PageRequete page) {
    return versPage(springData.findAll(pagination(page)));
  }

  @Override
  public NoteArtisan noteDe(Long profilArtisanId) {
    Object[] ligne = springData.statistiques(profilArtisanId).getFirst();
    long nombre = ((Number) ligne[1]).longValue();
    if (nombre == 0) {
      return NoteArtisan.AUCUN_AVIS;
    }
    return new NoteArtisan(((Number) ligne[0]).doubleValue(), (int) nombre);
  }

  @Override
  public List<Avis> trouverParClient(Long clientId) {
    return springData.findByClientId(clientId).stream()
        .map(AvisRepositoryJpa::versDomaine)
        .toList();
  }

  private static PageRequest pagination(PageRequete page) {
    return PageRequest.of(page.numero(), page.taille(), TRI);
  }

  private static PageResultat<Avis> versPage(Page<AvisEntity> trouves) {
    return new PageResultat<>(
        trouves.getContent().stream().map(AvisRepositoryJpa::versDomaine).toList(),
        trouves.getTotalElements());
  }

  private static boolean violeUniciteMission(Throwable erreur) {
    for (Throwable cause = erreur; cause != null; cause = cause.getCause()) {
      if (cause instanceof ConstraintViolationException violation
          && UNICITE_MISSION.equalsIgnoreCase(violation.getConstraintName())) {
        return true;
      }
    }
    return false;
  }

  private static Avis versDomaine(AvisEntity e) {
    return new Avis(
        e.getId(),
        e.getMissionId(),
        e.getProfilArtisanId(),
        e.getClientId(),
        e.getNote(),
        e.getCommentaire(),
        e.getCreeLe(),
        e.getMasqueLe());
  }

  private static AvisEntity versEntite(Avis a) {
    return new AvisEntity(
        a.getId(),
        a.getMissionId(),
        a.getProfilArtisanId(),
        a.getClientId(),
        (short) a.getNote(),
        a.getCommentaire(),
        a.getCreeLe(),
        a.getMasqueLe());
  }
}
