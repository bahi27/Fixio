package fr.bahi27.persistence.catalog;

import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface DocumentVerificationSpringData extends JpaRepository<DocumentVerificationEntity, Long> {

  boolean existsByCleStockage(String cleStockage);

  List<DocumentVerificationEntity> findByProfilArtisanIdOrderByEnvoyeLeAscIdAsc(
      Long profilArtisanId);

  @Query(
      "SELECT d FROM DocumentVerificationEntity d WHERE d.supprimerApres <= :maintenant"
          + " ORDER BY d.supprimerApres, d.id")
  List<DocumentVerificationEntity> trouverASupprimer(Instant maintenant, Pageable page);
}
