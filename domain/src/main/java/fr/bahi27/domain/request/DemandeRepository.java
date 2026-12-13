package fr.bahi27.domain.request;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.List;
import java.util.Optional;

public interface DemandeRepository {

  Optional<Demande> trouverParId(Long id);

  PageResultat<Demande> trouverPubliees(List<Long> specialiteIds, PageRequete page);

  PageResultat<Demande> trouverParClient(Long clientId, PageRequete page);

  /** Demandes du client encore en BROUILLON ou PUBLIEE. */
  long compterOuvertes(Long clientId);

  Demande sauvegarder(Demande demande);
}
