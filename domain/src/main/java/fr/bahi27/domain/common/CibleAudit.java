package fr.bahi27.domain.common;

/** Nature de l'objet vise par une action journalisee. */
public enum CibleAudit {
  UTILISATEUR,
  PROFIL_ARTISAN,
  DOCUMENT,
  DEMANDE,
  MISSION,
  AVIS,
  MESSAGE,
  PAIEMENT,
  VERSEMENT
}
