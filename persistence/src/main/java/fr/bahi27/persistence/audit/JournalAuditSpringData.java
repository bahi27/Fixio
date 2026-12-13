package fr.bahi27.persistence.audit;

import org.springframework.data.repository.Repository;

/**
 * Seule l'insertion est exposee : pas de {@code CrudRepository}, donc aucune methode de mise a jour
 * ni de suppression n'existe pour le journal.
 */
interface JournalAuditSpringData extends Repository<JournalAuditEntity, Long> {

  JournalAuditEntity save(JournalAuditEntity entite);
}
