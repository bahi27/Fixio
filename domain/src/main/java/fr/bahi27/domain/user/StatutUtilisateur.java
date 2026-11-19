package fr.bahi27.domain.user;

/** Etat du compte. Seul un compte ACTIF peut se connecter. */
public enum StatutUtilisateur {
  ACTIF,
  SUSPENDU,
  DESACTIVE
}
