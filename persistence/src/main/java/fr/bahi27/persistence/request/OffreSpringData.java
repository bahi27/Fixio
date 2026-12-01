package fr.bahi27.persistence.request;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface OffreSpringData extends JpaRepository<OffreEntity, Long> {

  List<OffreEntity> findByDemandeIdOrderByCreeLeAscIdAsc(Long demandeId);
}
