package fr.bahi27.domain.user;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UtilisateurRepository {

  Optional<Utilisateur> trouverParId(Long id);

  /** Lus en une seule fois par l'adaptateur ; les identifiants inconnus sont ignores. */
  default List<Utilisateur> trouverParIds(Collection<Long> ids) {
    return ids.stream().map(this::trouverParId).flatMap(Optional::stream).toList();
  }

  /** Vrai si un compte utilise ce fichier du stockage comme photo. */
  boolean existePhoto(String cleStockage);

  Optional<Utilisateur> trouverParEmail(String email);

  /** Comptes du plus recent au plus ancien, selon les criteres non nuls. */
  PageResultat<Utilisateur> rechercher(FiltreUtilisateurs filtre, PageRequete page);

  Utilisateur sauvegarder(Utilisateur utilisateur);
}
