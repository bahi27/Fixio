package fr.bahi27.persistence.request;

import java.util.Collection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface DemandeSpringData extends JpaRepository<DemandeEntity, Long> {

  Page<DemandeEntity> findByClientId(Long clientId, Pageable page);

  long countByClientIdAndStatutIn(Long clientId, Collection<String> statuts);

  Page<DemandeEntity> findByStatutAndSpecialiteIdIn(
      String statut, Collection<Long> specialiteIds, Pageable page);
}
