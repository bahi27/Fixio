package fr.bahi27.persistence.catalog;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Suppressions par requete directe : l'ancienne invitation part avant l'ajout de la nouvelle. */
interface InvitationArtisanSpringData extends JpaRepository<InvitationArtisanEntity, Long> {

  Optional<InvitationArtisanEntity> findByEmpreinte(String empreinte);

  @Modifying
  @Query("delete from InvitationArtisanEntity i where i.numeroSiret = :numeroSiret")
  void supprimerParSiret(@Param("numeroSiret") String numeroSiret);

  @Modifying
  @Query("delete from InvitationArtisanEntity i where i.expireLe <= :maintenant")
  void supprimerExpirees(@Param("maintenant") Instant maintenant);
}
