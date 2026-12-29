package fr.bahi27.persistence.catalog;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ProfilArtisanSpringData extends JpaRepository<ProfilArtisanEntity, Long> {

  Optional<ProfilArtisanEntity> findByUtilisateurId(Long utilisateurId);

  Page<ProfilArtisanEntity> findByStatutVerification(String statut, Pageable pageable);

  Optional<ProfilArtisanEntity> findByNumeroSiret(String numeroSiret);

  List<ProfilArtisanEntity> findByStatutVerificationAndVilleNormaliseeAndDisponibleTrue(
      String statut, String villeNormalisee);

  /** Recherche publique : seuls les profils verifies ayant la specialite dans la ville demandee. */
  @Query(
      """
      SELECT profil FROM ProfilArtisanEntity profil
      WHERE profil.statutVerification = 'VERIFIE'
        AND profil.villeNormalisee = :ville
        AND EXISTS (
          SELECT lien FROM ArtisanSpecialiteEntity lien
          WHERE lien.profilArtisanId = profil.id
            AND lien.specialiteId = :specialiteId)
      """)
  Page<ProfilArtisanEntity> rechercherVerifies(
      @Param("specialiteId") Long specialiteId, @Param("ville") String ville, Pageable pageable);
}
