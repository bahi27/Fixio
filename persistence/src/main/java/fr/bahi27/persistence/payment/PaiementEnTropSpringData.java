package fr.bahi27.persistence.payment;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaiementEnTropSpringData extends JpaRepository<PaiementEnTropEntity, Long> {

  Optional<PaiementEnTropEntity> findByPaiementExterne(String paiementExterne);
}
