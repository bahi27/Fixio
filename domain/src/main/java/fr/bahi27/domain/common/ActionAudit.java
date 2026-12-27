package fr.bahi27.domain.common;

/** Actions journalisees, chacune avec la nature de sa cible. */
public enum ActionAudit {
  ARTISAN_VERIFIE(CibleAudit.PROFIL_ARTISAN),
  ARTISAN_REFUSE(CibleAudit.PROFIL_ARTISAN),
  DOCUMENT_ENVOYE(CibleAudit.DOCUMENT),
  DOCUMENT_SUPPRIME(CibleAudit.DOCUMENT),
  DOCUMENT_CONSULTE(CibleAudit.DOCUMENT),
  DOCUMENT_PURGE(CibleAudit.DOCUMENT),
  UTILISATEUR_SUSPENDU(CibleAudit.UTILISATEUR),
  UTILISATEUR_REACTIVE(CibleAudit.UTILISATEUR),
  /** Fiche d'un compte ouverte par l'administration : elle montre ses coordonnees. */
  COMPTE_CONSULTE(CibleAudit.UTILISATEUR),
  COMPTE_SUPPRIME(CibleAudit.UTILISATEUR),
  DEMANDE_MASQUEE(CibleAudit.DEMANDE),
  DEMANDE_DEMASQUEE(CibleAudit.DEMANDE),
  MISSION_ANNULEE(CibleAudit.MISSION),
  AVIS_MASQUE(CibleAudit.AVIS),
  MESSAGE_MASQUE(CibleAudit.MESSAGE),
  SIGNALEMENT_CLASSE(CibleAudit.MESSAGE),
  PAIEMENT_RECU(CibleAudit.PAIEMENT),
  PAIEMENT_LIBERE(CibleAudit.PAIEMENT),
  PAIEMENT_REMBOURSE(CibleAudit.PAIEMENT),
  PAIEMENT_LITIGE(CibleAudit.PAIEMENT),
  PAIEMENT_EN_TROP_RECU(CibleAudit.PAIEMENT),
  PAIEMENT_EN_TROP_REMBOURSE(CibleAudit.PAIEMENT),
  COMPTE_VERSEMENT_CREE(CibleAudit.PROFIL_ARTISAN),
  COMPTE_VERSEMENT_MIS_A_JOUR(CibleAudit.PROFIL_ARTISAN),
  VERSEMENT_PREVU(CibleAudit.VERSEMENT),
  VERSEMENT_EFFECTUE(CibleAudit.VERSEMENT),
  VERSEMENT_ECHOUE(CibleAudit.VERSEMENT),
  VERSEMENT_RELANCE(CibleAudit.VERSEMENT),
  VERSEMENT_ANNULE(CibleAudit.VERSEMENT);

  private final CibleAudit cible;

  ActionAudit(CibleAudit cible) {
    this.cible = cible;
  }

  public CibleAudit getCible() {
    return cible;
  }
}
