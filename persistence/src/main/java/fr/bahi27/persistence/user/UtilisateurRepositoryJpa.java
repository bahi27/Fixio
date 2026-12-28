package fr.bahi27.persistence.user;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.user.FiltreUtilisateurs;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class UtilisateurRepositoryJpa implements UtilisateurRepository {

  private final UtilisateurSpringData springData;
  private final EntityManager entityManager;

  public UtilisateurRepositoryJpa(UtilisateurSpringData springData, EntityManager entityManager) {
    this.springData = springData;
    this.entityManager = entityManager;
  }

  @Override
  public Optional<Utilisateur> trouverParId(Long id) {
    return springData.findById(id).map(UtilisateurMapper::versDomaine);
  }

  @Override
  public List<Utilisateur> trouverParIds(Collection<Long> ids) {
    return springData.findAllById(ids).stream().map(UtilisateurMapper::versDomaine).toList();
  }

  @Override
  public boolean existePhoto(String cleStockage) {
    return springData.existsByPhotoCle(cleStockage);
  }

  @Override
  public Optional<Utilisateur> trouverParEmail(String email) {
    return springData.findByEmail(email).map(UtilisateurMapper::versDomaine);
  }

  @Override
  @Transactional(readOnly = true)
  public PageResultat<Utilisateur> rechercher(FiltreUtilisateurs filtre, PageRequete page) {
    CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    CriteriaQuery<UtilisateurEntity> requete = cb.createQuery(UtilisateurEntity.class);
    Root<UtilisateurEntity> compte = requete.from(UtilisateurEntity.class);
    requete
        .where(criteres(cb, compte, filtre))
        .orderBy(cb.desc(compte.get("creeLe")), cb.desc(compte.get("id")));
    List<Utilisateur> comptes =
        entityManager
            .createQuery(requete)
            .setFirstResult(page.numero() * page.taille())
            .setMaxResults(page.taille())
            .getResultList()
            .stream()
            .map(UtilisateurMapper::versDomaine)
            .toList();
    return new PageResultat<>(comptes, compter(cb, filtre));
  }

  private long compter(CriteriaBuilder cb, FiltreUtilisateurs filtre) {
    CriteriaQuery<Long> requete = cb.createQuery(Long.class);
    Root<UtilisateurEntity> compte = requete.from(UtilisateurEntity.class);
    requete.select(cb.count(compte)).where(criteres(cb, compte, filtre));
    return entityManager.createQuery(requete).getSingleResult();
  }

  private static Predicate[] criteres(
      CriteriaBuilder cb, Root<UtilisateurEntity> compte, FiltreUtilisateurs filtre) {
    List<Predicate> criteres = new ArrayList<>();
    if (filtre.role() != null) {
      criteres.add(cb.equal(compte.get("role"), filtre.role()));
    }
    if (filtre.statut() != null) {
      criteres.add(cb.equal(compte.get("statut"), filtre.statut()));
    }
    if (filtre.email() != null) {
      criteres.add(cb.equal(compte.get("email"), filtre.email()));
    }
    return criteres.toArray(Predicate[]::new);
  }

  @Override
  public Utilisateur sauvegarder(Utilisateur utilisateur) {
    UtilisateurEntity enregistre = springData.save(UtilisateurMapper.versEntite(utilisateur));
    return UtilisateurMapper.versDomaine(enregistre);
  }
}
