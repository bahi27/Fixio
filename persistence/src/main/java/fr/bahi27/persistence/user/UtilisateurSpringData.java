package fr.bahi27.persistence.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface UtilisateurSpringData extends JpaRepository<UtilisateurEntity, Long> {

  Optional<UtilisateurEntity> findByEmail(String email);

  boolean existsByPhotoCle(String photoCle);
}
