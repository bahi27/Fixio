package fr.bahi27.persistence.user;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface AdresseSpringData extends JpaRepository<AdresseEntity, Long> {

  List<AdresseEntity> findByUtilisateurIdAndSupprimeeLeIsNull(Long utilisateurId);

  List<AdresseEntity> findByUtilisateurId(Long utilisateurId);
}
