package fr.bahi27.persistence.review;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AvisSpringData extends JpaRepository<AvisEntity, Long> {

  Optional<AvisEntity> findByMissionId(Long missionId);

  Page<AvisEntity> findByProfilArtisanIdAndMasqueLeIsNull(Long profilArtisanId, Pageable page);

  List<AvisEntity> findByClientId(Long clientId);

  /** Moyenne et nombre des avis visibles ; la moyenne est nulle sans avis. */
  @Query(
      "select avg(a.note), count(a) from AvisEntity a"
          + " where a.profilArtisanId = :profilArtisanId and a.masqueLe is null")
  List<Object[]> statistiques(@Param("profilArtisanId") Long profilArtisanId);
}
