package fr.bahi27.persistence.user;

import fr.bahi27.domain.user.UsageJeton;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface JetonCourrielSpringData extends JpaRepository<JetonCourrielEntity, Long> {

  Optional<JetonCourrielEntity> findByEmpreinte(String empreinte);

  @Modifying
  @Query(
      "update JetonCourrielEntity j set j.utiliseLe = :maintenant"
          + " where j.utilisateurId = :utilisateurId and j.usage = :usage and j.utiliseLe is null")
  int invaliderOuverts(
      @Param("utilisateurId") Long utilisateurId,
      @Param("usage") UsageJeton usage,
      @Param("maintenant") Instant maintenant);

  void deleteByUtilisateurId(Long utilisateurId);
}
