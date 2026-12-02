package fr.bahi27.domain.request;

/** Cycle de vie d'une demande. TERMINEE n'est atteint qu'avec la fin de la mission. */
public enum StatutDemande {
  BROUILLON,
  PUBLIEE,
  ATTRIBUEE,
  TERMINEE,
  ANNULEE
}
