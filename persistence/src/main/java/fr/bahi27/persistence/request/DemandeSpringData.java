package fr.bahi27.persistence.request;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface DemandeSpringData
    extends JpaRepository<DemandeEntity, Long>, JpaSpecificationExecutor<DemandeEntity> {

  Page<DemandeEntity> findByClientId(Long clientId, Pageable page);

  long countByClientIdAndStatutIn(Long clientId, Collection<String> statuts);

  Page<DemandeEntity> findByStatutAndSpecialiteIdInAndCodePostalNotInAndMasqueeLeIsNull(
      String statut,
      Collection<Long> specialiteIds,
      Collection<String> codesPostauxExclus,
      Pageable page);

  @Query(
      "select d.id from DemandeEntity d where d.statut = 'PUBLIEE'"
          + " and (d.dateInterventionSouhaitee < :maintenant or d.modifieLe < :inchangeeDepuis)"
          + " order by d.id")
  List<Long> findIdsAExpirer(
      @Param("maintenant") Instant maintenant,
      @Param("inchangeeDepuis") Instant inchangeeDepuis,
      Pageable limite);
}
