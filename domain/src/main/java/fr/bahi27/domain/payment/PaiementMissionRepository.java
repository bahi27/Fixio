package fr.bahi27.domain.payment;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.Optional;

public interface PaiementMissionRepository {

  PaiementMission sauvegarder(PaiementMission paiement);

  Optional<PaiementMission> trouverParId(Long id);

  Optional<PaiementMission> trouverParMission(Long missionId);

  /** Par la reference du prestataire : les evenements de remboursement et de litige. */
  Optional<PaiementMission> trouverParPaiementExterne(String paiementExterne);

  /** Paiements d'un artisan, les plus recents d'abord. */
  PageResultat<PaiementMission> trouverParArtisan(Long profilArtisanId, PageRequete page);

  /** Tableau de bord : filtre facultatif sur le statut et sur le litige. */
  PageResultat<PaiementMission> trouver(FiltrePaiements filtre, PageRequete page);
}
