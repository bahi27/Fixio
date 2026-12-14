package fr.bahi27.domain.common;

/**
 * Journal d'audit des actions sensibles, en ajout seulement : aucune ligne n'est jamais modifiee ni
 * supprimee. Un evenement ne contient jamais de mot de passe ni de jeton.
 */
public interface Audit {

  /** Ajoute un evenement ; appele dans la transaction de l'action qu'il decrit. */
  void enregistrer(EvenementAudit evenement);

  /** Evenements les plus recents d'abord ; chaque critere nul est ignore. */
  PageResultat<EvenementAudit> rechercher(FiltreAudit filtre, PageRequete page);
}
