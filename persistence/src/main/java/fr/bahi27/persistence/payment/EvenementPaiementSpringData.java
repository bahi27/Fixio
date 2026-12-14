package fr.bahi27.persistence.payment;

import java.time.Instant;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/** Pas d'entite : une seule ecriture, sans lecture, qui ne leve jamais de violation d'unicite. */
public interface EvenementPaiementSpringData extends Repository<PaiementMissionEntity, Long> {

  /** 1 si l'evenement est nouveau, 0 s'il etait deja enregistre. */
  @Modifying
  @Query(
      value =
          "INSERT INTO evenement_paiement (id, type, recu_le) VALUES (:id, :type, :recuLe)"
              + " ON CONFLICT (id) DO NOTHING",
      nativeQuery = true)
  int inserer(@Param("id") String id, @Param("type") String type, @Param("recuLe") Instant recuLe);
}
