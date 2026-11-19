package fr.bahi27.persistence.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface JetonSpringData extends JpaRepository<JetonEntity, Long> {

  Optional<JetonEntity> findByEmpreinte(String empreinte);

  void deleteByUtilisateurId(Long utilisateurId);
}
