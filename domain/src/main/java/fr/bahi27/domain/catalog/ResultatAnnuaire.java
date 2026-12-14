package fr.bahi27.domain.catalog;

/** Ce que l'Annuaire des entreprises dit d'un SIRET au moment du controle. */
public enum ResultatAnnuaire {
  /** Etablissement trouve et en activite. */
  ACTIF,
  /** Etablissement trouve mais ferme : le profil est refuse a la saisie. */
  FERME,
  /**
   * Aucun etablissement trouve. Pas un refus : un entrepreneur individuel peut demander que ses
   * donnees ne soient pas diffusees, et il n'apparait alors pas dans l'annuaire.
   */
  INTROUVABLE,
  /** Annuaire injoignable ou controle desactive : l'administrateur verifie sur document. */
  NON_CONTROLE
}
