package fr.bahi27.domain.request;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OffreRepository {

  Optional<Offre> trouverParId(Long id);

  /** Toutes les offres d'une demande, pour les traitements internes (acceptation, annulation). */
  List<Offre> trouverParDemande(Long demandeId);

  /** Offres recues sur une demande, les plus recentes d'abord, pour l'affichage au client. */
  PageResultat<Offre> trouverParDemande(Long demandeId, PageRequete page);

  Optional<Offre> trouverParDemandeEtArtisan(Long demandeId, Long artisanId);

  /** Offres d'un artisan, les plus recentes d'abord. */
  PageResultat<Offre> trouverParArtisan(Long artisanId, PageRequete page);

  /** Offres EN_ATTENTE d'un artisan, toutes demandes confondues. */
  long compterEnAttente(Long artisanId);

  /** Offres encore EN_ATTENTE dont la date d'expiration est passee, les plus anciennes d'abord. */
  List<Offre> trouverEnAttenteExpirees(Instant maintenant, int limite);

  /** ADMIN : toutes les offres, filtrees, les plus recentes d'abord. */
  PageResultat<Offre> rechercher(FiltreOffres filtre, PageRequete page);

  /**
   * Sauvegarde ; une seconde offre du meme artisan sur la meme demande leve une
   * RegleMetierException, meme si deux requetes arrivent en meme temps.
   */
  Offre sauvegarder(Offre offre);

  /**
   * Offres de plusieurs demandes, pour un ecran qui les resume. Les adaptateurs les lisent en une
   * seule requete ; cette version par defaut sert aux depots en memoire des tests.
   */
  default List<Offre> trouverParDemandes(Collection<Long> demandeIds) {
    return demandeIds.stream().flatMap(id -> trouverParDemande(id).stream()).toList();
  }

  /** Plusieurs offres d'un coup ; meme remarque que trouverParDemandes. */
  default List<Offre> trouverParIds(Collection<Long> ids) {
    return ids.stream().flatMap(id -> trouverParId(id).stream()).toList();
  }
}
