package fr.bahi27.domain.common;

import java.time.Instant;

/**
 * Journal d'audit des actions sensibles, en ajout seulement : aucune ligne n'est jamais supprimee.
 * Seule exception, imposee par la duree de conservation des donnees personnelles : l'adresse IP
 * devient nulle apres ce delai (la base refuse toute autre modification). Un evenement ne contient
 * jamais de mot de passe ni de jeton.
 */
public interface Audit {

  /** Ajoute un evenement ; appele dans la transaction de l'action qu'il decrit. */
  void enregistrer(EvenementAudit evenement);

  /** Evenements les plus recents d'abord ; chaque critere nul est ignore. */
  PageResultat<EvenementAudit> rechercher(FiltreAudit filtre, PageRequete page);

  /** Oublie l'adresse IP des evenements anterieurs a la limite ; rend le nombre de lignes. */
  int oublierAdressesIp(Instant limite);
}
