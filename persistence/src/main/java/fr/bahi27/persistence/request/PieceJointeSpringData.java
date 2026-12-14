package fr.bahi27.persistence.request;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface PieceJointeSpringData extends JpaRepository<PieceJointeEntity, Long> {

  List<PieceJointeEntity> findByDemandeIdOrderByCreeLeAscIdAsc(Long demandeId);

  boolean existsByCleStockage(String cleStockage);
}
