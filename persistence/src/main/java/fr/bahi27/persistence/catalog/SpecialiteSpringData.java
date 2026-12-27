package fr.bahi27.persistence.catalog;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpecialiteSpringData extends JpaRepository<SpecialiteEntity, Long> {

  Optional<SpecialiteEntity> findByNom(String nom);

  Optional<SpecialiteEntity> findByCategorieIdAndNom(Long categorieId, String nom);

  Page<SpecialiteEntity> findByCategorieId(Long categorieId, Pageable pageable);

  List<SpecialiteEntity> findByCategorieIdIn(List<Long> categorieIds);
}
