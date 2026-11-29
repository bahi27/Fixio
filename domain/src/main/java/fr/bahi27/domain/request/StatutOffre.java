package fr.bahi27.domain.request;

/** Cycle de vie d'une offre : seule une offre EN_ATTENTE peut encore changer. */
public enum StatutOffre {
  EN_ATTENTE,
  ACCEPTEE,
  REFUSEE,
  RETIREE,
  EXPIREE
}
