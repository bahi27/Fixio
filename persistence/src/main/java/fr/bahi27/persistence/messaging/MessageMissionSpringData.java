package fr.bahi27.persistence.messaging;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageMissionSpringData extends JpaRepository<MessageMissionEntity, Long> {

  Page<MessageMissionEntity> findByMissionId(Long missionId, Pageable page);

  Page<MessageMissionEntity> findBySignaleLeIsNotNullAndClasseLeIsNullAndMasqueLeIsNull(
      Pageable page);

  List<MessageMissionEntity> findByAuteurId(Long auteurId);
}
