package fr.bahi27.persistence.audit;

import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.FiltreAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Journal d'audit en base : insertion, et lecture filtree des plus recents aux plus anciens. */
@Repository
public class AuditJpa implements Audit {

  private final JournalAuditSpringData springData;
  private final EntityManager entityManager;

  public AuditJpa(JournalAuditSpringData springData, EntityManager entityManager) {
    this.springData = springData;
    this.entityManager = entityManager;
  }

  @Override
  @Transactional
  public void enregistrer(EvenementAudit evenement) {
    springData.save(JournalAuditEntity.depuis(evenement));
  }

  @Override
  @Transactional(readOnly = true)
  public PageResultat<EvenementAudit> rechercher(FiltreAudit filtre, PageRequete page) {
    CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    CriteriaQuery<JournalAuditEntity> requete = cb.createQuery(JournalAuditEntity.class);
    Root<JournalAuditEntity> ligne = requete.from(JournalAuditEntity.class);
    requete
        .where(criteres(cb, ligne, filtre))
        .orderBy(cb.desc(ligne.get("creeLe")), cb.desc(ligne.get("id")));
    List<EvenementAudit> evenements =
        entityManager
            .createQuery(requete)
            .setFirstResult(page.numero() * page.taille())
            .setMaxResults(page.taille())
            .getResultList()
            .stream()
            .map(JournalAuditEntity::versDomaine)
            .toList();
    return new PageResultat<>(evenements, compter(cb, filtre));
  }

  private long compter(CriteriaBuilder cb, FiltreAudit filtre) {
    CriteriaQuery<Long> requete = cb.createQuery(Long.class);
    Root<JournalAuditEntity> ligne = requete.from(JournalAuditEntity.class);
    requete.select(cb.count(ligne)).where(criteres(cb, ligne, filtre));
    return entityManager.createQuery(requete).getSingleResult();
  }

  private static Predicate[] criteres(
      CriteriaBuilder cb, Root<JournalAuditEntity> ligne, FiltreAudit filtre) {
    List<Predicate> criteres = new ArrayList<>();
    egal(cb, ligne, criteres, "action", filtre.action());
    egal(cb, ligne, criteres, "acteurId", filtre.acteurId());
    egal(cb, ligne, criteres, "cible", filtre.cible());
    egal(cb, ligne, criteres, "cibleId", filtre.cibleId());
    if (filtre.depuis() != null) {
      criteres.add(cb.greaterThanOrEqualTo(ligne.get("creeLe"), filtre.depuis()));
    }
    if (filtre.jusqua() != null) {
      criteres.add(cb.lessThanOrEqualTo(ligne.get("creeLe"), filtre.jusqua()));
    }
    return criteres.toArray(Predicate[]::new);
  }

  private static void egal(
      CriteriaBuilder cb,
      Root<JournalAuditEntity> ligne,
      List<Predicate> criteres,
      String champ,
      Object valeur) {
    if (valeur != null) {
      criteres.add(cb.equal(ligne.get(champ), valeur));
    }
  }

  @Override
  @Transactional
  public int oublierAdressesIp(Instant limite) {
    return springData.oublierAdressesIp(limite);
  }
}
