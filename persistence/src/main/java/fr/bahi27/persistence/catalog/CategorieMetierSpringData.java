package fr.bahi27.persistence.catalog;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface CategorieMetierSpringData extends JpaRepository<CategorieMetierEntity, Long> {

  Optional<CategorieMetierEntity> findByNom(String nom);
}
