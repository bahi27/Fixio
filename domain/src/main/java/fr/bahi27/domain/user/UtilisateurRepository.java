package fr.bahi27.domain.user;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.Optional;

public interface UtilisateurRepository {

  Optional<Utilisateur> trouverParId(Long id);

  Optional<Utilisateur> trouverParEmail(String email);

  /** Comptes du plus recent au plus ancien, selon les criteres non nuls. */
  PageResultat<Utilisateur> rechercher(FiltreUtilisateurs filtre, PageRequete page);

  Utilisateur sauvegarder(Utilisateur utilisateur);
}
