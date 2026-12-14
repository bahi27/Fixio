package fr.bahi27.persistence.payment;

import fr.bahi27.domain.payment.EtatCompteVersement;
import fr.bahi27.domain.payment.StatutTransfert;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransfertArtisanSpringData
    extends JpaRepository<TransfertArtisanEntity, Long>,
        JpaSpecificationExecutor<TransfertArtisanEntity> {

  Optional<TransfertArtisanEntity> findByPaiementId(Long paiementId);

  Optional<TransfertArtisanEntity> findByTransfertExterne(String transfertExterne);

  Page<TransfertArtisanEntity> findByProfilArtisanId(Long profilArtisanId, Pageable page);

  @Query(
      """
      select t.id from TransfertArtisanEntity t
      where (t.statut = :aRelancer and t.tentatives < :tentativesMax)
         or (t.statut = :enCours and t.tenteLe < :enCoursAvant)
         or (t.statut = :enAttente and exists (
               select c.id from CompteVersementEntity c
               where c.profilArtisanId = t.profilArtisanId and c.etat = :actif))
      order by t.id
      """)
  List<Long> trouverIdsAReprendre(
      @Param("aRelancer") StatutTransfert aRelancer,
      @Param("enCours") StatutTransfert enCours,
      @Param("enAttente") StatutTransfert enAttente,
      @Param("actif") EtatCompteVersement actif,
      @Param("tentativesMax") int tentativesMax,
      @Param("enCoursAvant") Instant enCoursAvant,
      Pageable limite);
}
