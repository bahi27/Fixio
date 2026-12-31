package fr.bahi27.domain.request;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface DemandeRepository {

  Optional<Demande> trouverParId(Long id);

  /** Demandes publiees et non masquees des specialites donnees. */
  PageResultat<Demande> trouverPubliees(
      List<Long> specialiteIds, Set<String> codesPostauxExclus, PageRequete page);

  PageResultat<Demande> trouverParClient(Long clientId, PageRequete page);

  /** Demandes du client encore en BROUILLON ou PUBLIEE. */
  long compterOuvertes(Long clientId);

  /** ADMIN : toutes les demandes, filtrees, les plus recentes d'abord. */
  PageResultat<Demande> rechercher(FiltreDemandes filtre, PageRequete page);

  Demande sauvegarder(Demande demande);

  /** Identifiants des demandes publiees a expirer (voir Demande.estAExpirer), par lots. */
  List<Long> trouverIdsAExpirer(Instant maintenant, Instant inchangeeDepuis, int limite);

  /** Plusieurs demandes d'un coup : une seule requete dans les adaptateurs. */
  default List<Demande> trouverParIds(Collection<Long> ids) {
    return ids.stream().flatMap(id -> trouverParId(id).stream()).toList();
  }
}
