package fr.bahi27.persistence.mission;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface MissionSpringData
    extends JpaRepository<MissionEntity, Long>, JpaSpecificationExecutor<MissionEntity> {

  Optional<MissionEntity> findByOffreId(Long offreId);

  List<MissionEntity> findByOffreIdIn(Collection<Long> offreIds);

  /**
   * Le client se deduit de la demande, l'artisan de l'offre : la mission ne les recopie pas. Une
   * seule sous-requete en "union all" passe par l'index unique de mission.offre_id ; deux "in"
   * relies par "or" parcouraient toute la table (mesure : docs/decisions/007-index-mesures.md).
   */
  @Query(
      """
      select m from MissionEntity m
      where m.offreId in (
          select o.id from OffreEntity o, DemandeEntity d
          where d.id = o.demandeId and d.clientId = :utilisateurId
          union all
          select o.id from OffreEntity o, ProfilArtisanEntity p
          where p.id = o.artisanId and p.utilisateurId = :utilisateurId)
      and (:statut is null or m.statut = :statut)
      """)
  Page<MissionEntity> trouverParUtilisateur(
      @Param("utilisateurId") Long utilisateurId, @Param("statut") String statut, Pageable page);
}
