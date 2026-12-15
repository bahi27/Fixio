package fr.bahi27.persistence.payment;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CompteVersementSpringData
    extends JpaRepository<CompteVersementEntity, Long>,
        JpaSpecificationExecutor<CompteVersementEntity> {

  Optional<CompteVersementEntity> findByProfilArtisanId(Long profilArtisanId);

  Optional<CompteVersementEntity> findByCompteExterne(String compteExterne);
}
