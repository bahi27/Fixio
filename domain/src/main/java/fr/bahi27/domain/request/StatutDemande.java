package fr.bahi27.domain.request;

/** Cycle de vie d'une demande. TERMINEE ne sera atteint qu'avec les missions (phase 4). */
public enum StatutDemande {
  BROUILLON,
  PUBLIEE,
  ATTRIBUEE,
  TERMINEE,
  ANNULEE
}
