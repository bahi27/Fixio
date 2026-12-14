package fr.bahi27.persistence.payment;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PaiementMissionSpringData
    extends JpaRepository<PaiementMissionEntity, Long>,
        JpaSpecificationExecutor<PaiementMissionEntity> {

  Optional<PaiementMissionEntity> findByMissionId(Long missionId);

  Optional<PaiementMissionEntity> findByPaiementExterne(String paiementExterne);

  Page<PaiementMissionEntity> findByProfilArtisanId(Long profilArtisanId, Pageable page);
}
