package fr.bahi27.domain.catalog;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.List;
import java.util.Optional;

public interface ProfilArtisanRepository {

  Optional<ProfilArtisan> trouverParId(Long id);

  Optional<ProfilArtisan> trouverParUtilisateur(Long utilisateurId);

  Optional<ProfilArtisan> trouverParSiret(String numeroSiret);

  /** Recherche paginee : seuls les profils verifies sont retournes par le service. */
  PageResultat<ProfilArtisan> rechercher(Long specialiteId, String ville, PageRequete page);

  /** Profils d'un statut, les plus anciens d'abord : le premier arrive est le premier traite. */
  PageResultat<ProfilArtisan> trouverParStatut(StatutVerification statut, PageRequete page);

  /** Artisans verifies et disponibles d'une ville (nom normalise). */
  List<ProfilArtisan> trouverDisponibles(String villeNormalisee);

  /**
   * Profils demandes en une seule lecture, dans un ordre quelconque ; les ids inconnus sont
   * ignores.
   */
  List<ProfilArtisan> trouverParIds(List<Long> ids);

  ProfilArtisan sauvegarder(ProfilArtisan profil);
}
