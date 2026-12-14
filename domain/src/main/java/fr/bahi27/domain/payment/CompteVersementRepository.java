package fr.bahi27.domain.payment;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.Optional;

/** Un compte de versement par profil artisan. */
public interface CompteVersementRepository {

  CompteVersement sauvegarder(CompteVersement compte);

  Optional<CompteVersement> trouverParProfilArtisan(Long profilArtisanId);

  /** Par l'identifiant du prestataire : les evenements de mise a jour du compte. */
  Optional<CompteVersement> trouverParCompteExterne(String compteExterne);

  /** Administration : filtre facultatif sur l'etat, les plus recents d'abord. */
  PageResultat<CompteVersement> trouver(EtatCompteVersement etat, PageRequete page);
}
