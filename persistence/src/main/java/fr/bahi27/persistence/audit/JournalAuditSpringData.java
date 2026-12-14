package fr.bahi27.persistence.audit;

import java.time.Instant;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/**
 * Seule l'insertion est exposee : pas de {@code CrudRepository}, donc aucune methode de mise a jour
 * ni de suppression n'existe pour le journal.
 */
interface JournalAuditSpringData extends Repository<JournalAuditEntity, Long> {

  JournalAuditEntity save(JournalAuditEntity entite);

  /** Seule ecriture admise apres l'insertion (V15) : l'adresse IP devient nulle. */
  @Modifying
  @Query(
      value =
          "UPDATE journal_audit SET adresse_ip = NULL"
              + " WHERE adresse_ip IS NOT NULL AND cree_le < :limite",
      nativeQuery = true)
  int oublierAdressesIp(@Param("limite") Instant limite);
}
