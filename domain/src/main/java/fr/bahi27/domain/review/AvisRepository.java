package fr.bahi27.domain.review;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.List;
import java.util.Optional;

/** Port de persistance des avis. Un second avis sur la meme mission est refuse par la base. */
public interface AvisRepository {

  Avis sauvegarder(Avis avis);

  Optional<Avis> trouverParId(Long id);

  Optional<Avis> trouverParMission(Long missionId);

  /** Avis visibles d'un artisan, les plus recents d'abord. */
  PageResultat<Avis> trouverVisiblesParArtisan(Long profilArtisanId, PageRequete page);

  /** Tous les avis, masques compris, les plus recents d'abord : moderation. */
  PageResultat<Avis> trouverTous(PageRequete page);

  /** Moyenne et nombre des avis visibles de l'artisan. */
  NoteArtisan noteDe(Long profilArtisanId);

  /** Avis donnes par un client : export et suppression de son compte. */
  List<Avis> trouverParClient(Long clientId);
}
