package fr.bahi27.domain.payment;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.Optional;

public interface PaiementEnTropRepository {

  PaiementEnTrop sauvegarder(PaiementEnTrop enTrop);

  Optional<PaiementEnTrop> trouverParId(Long id);

  /** Un paiement du prestataire n'est releve qu'une fois, meme recu par deux chemins. */
  Optional<PaiementEnTrop> trouverParPaiementExterne(String paiementExterne);

  /** Tableau de bord : les plus recents d'abord. */
  PageResultat<PaiementEnTrop> trouver(PageRequete page);
}
