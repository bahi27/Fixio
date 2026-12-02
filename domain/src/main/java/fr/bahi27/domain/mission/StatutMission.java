package fr.bahi27.domain.mission;

/**
 * Cycle de vie d'une mission : PLANIFIEE -> EN_COURS -> TERMINEE, et ANNULEE depuis PLANIFIEE ou
 * EN_COURS. TERMINEE et ANNULEE sont definitifs.
 */
public enum StatutMission {
  PLANIFIEE,
  EN_COURS,
  TERMINEE,
  ANNULEE
}
