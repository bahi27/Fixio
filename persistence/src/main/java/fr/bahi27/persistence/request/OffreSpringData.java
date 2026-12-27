package fr.bahi27.persistence.request;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

interface OffreSpringData
    extends JpaRepository<OffreEntity, Long>, JpaSpecificationExecutor<OffreEntity> {

  List<OffreEntity> findByDemandeIdOrderByCreeLeAscIdAsc(Long demandeId);

  List<OffreEntity> findByDemandeIdInOrderByCreeLeAscIdAsc(Collection<Long> demandeIds);

  Optional<OffreEntity> findByDemandeIdAndArtisanId(Long demandeId, Long artisanId);

  Page<OffreEntity> findByArtisanId(Long artisanId, Pageable page);

  long countByArtisanIdAndStatut(Long artisanId, String statut);

  Page<OffreEntity> findByDemandeId(Long demandeId, Pageable page);

  List<OffreEntity> findByStatutAndDateExpirationLessThanEqual(
      String statut, Instant maintenant, Pageable limite);
}
