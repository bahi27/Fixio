package fr.bahi27.domain.payment;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Un transfert au plus par mission et par paiement. */
public interface TransfertArtisanRepository {

  TransfertArtisan sauvegarder(TransfertArtisan transfert);

  Optional<TransfertArtisan> trouverParId(Long id);

  Optional<TransfertArtisan> trouverParPaiement(Long paiementId);

  Optional<TransfertArtisan> trouverParTransfertExterne(String transfertExterne);

  /** Versements d'un artisan, les plus recents d'abord. */
  PageResultat<TransfertArtisan> trouverParArtisan(Long profilArtisanId, PageRequete page);

  /** Administration : filtre facultatif sur le statut, les plus recents d'abord. */
  PageResultat<TransfertArtisan> trouver(StatutTransfert statut, PageRequete page);

  /**
   * Identifiants a reprendre : A_RELANCER sous le plafond de tentatives, EN_ATTENTE_COMPTE dont le
   * compte est actif, EN_COURS reserves avant {@code enCoursAvant}.
   */
  List<Long> trouverIdsAReprendre(int tentativesMax, Instant enCoursAvant, int limite);
}
