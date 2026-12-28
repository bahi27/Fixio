package fr.bahi27.persistence.notification;

import fr.bahi27.domain.notification.TypeNotification;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationSpringData extends JpaRepository<NotificationEntity, Long> {

  Page<NotificationEntity> findByUtilisateurId(Long utilisateurId, Pageable page);

  long countByUtilisateurIdAndLueLeIsNull(Long utilisateurId);

  boolean existsByUtilisateurIdAndTypeAndCibleIdAndLueLeIsNull(
      Long utilisateurId, TypeNotification type, Long cibleId);

  @Modifying
  @Query(
      "update NotificationEntity n set n.lueLe = :maintenant"
          + " where n.utilisateurId = :utilisateurId and n.lueLe is null")
  int marquerToutesLues(
      @Param("utilisateurId") Long utilisateurId, @Param("maintenant") Instant maintenant);

  @Modifying
  @Query("delete from NotificationEntity n where n.type = :type and n.objetId = :objetId")
  int supprimerParObjet(@Param("type") TypeNotification type, @Param("objetId") Long objetId);

  @Modifying
  @Query("delete from NotificationEntity n where n.utilisateurId = :utilisateurId")
  int supprimerParUtilisateur(@Param("utilisateurId") Long utilisateurId);
}
