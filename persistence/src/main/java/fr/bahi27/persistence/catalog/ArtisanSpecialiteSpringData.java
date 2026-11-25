package fr.bahi27.persistence.catalog;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface ArtisanSpecialiteSpringData extends JpaRepository<ArtisanSpecialiteEntity, Long> {

  List<ArtisanSpecialiteEntity> findByProfilArtisanId(Long profilArtisanId);

  List<ArtisanSpecialiteEntity> findByProfilArtisanIdIn(List<Long> profilArtisanIds);
}
