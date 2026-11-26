package fr.bahi27.domain.catalog;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.Optional;

public interface ProfilArtisanRepository {

  Optional<ProfilArtisan> trouverParId(Long id);

  Optional<ProfilArtisan> trouverParUtilisateur(Long utilisateurId);

  Optional<ProfilArtisan> trouverParSiret(String numeroSiret);

  /** Recherche paginee : seuls les profils verifies sont retournes par le service. */
  PageResultat<ProfilArtisan> rechercher(Long specialiteId, String ville, PageRequete page);

  ProfilArtisan sauvegarder(ProfilArtisan profil);
}
