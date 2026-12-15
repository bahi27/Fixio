package fr.bahi27.domain.mission;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.Optional;

public interface MissionRepository {

  Optional<Mission> trouverParId(Long id);

  Optional<Mission> trouverParOffre(Long offreId);

  /**
   * Missions dont l'utilisateur est le client de la demande ou l'artisan de l'offre acceptee ;
   * statut nul : toutes.
   */
  PageResultat<Mission> trouverParUtilisateur(
      Long utilisateurId, StatutMission statut, PageRequete page);

  /** ADMIN : toutes les missions, filtrees, les plus recentes d'abord. */
  PageResultat<Mission> rechercher(FiltreMissions filtre, PageRequete page);

  Mission sauvegarder(Mission mission);
}
