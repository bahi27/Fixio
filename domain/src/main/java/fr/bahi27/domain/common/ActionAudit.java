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
  COMPTE_SUPPRIME(CibleAudit.UTILISATEUR),
  DEMANDE_MASQUEE(CibleAudit.DEMANDE),
  DEMANDE_DEMASQUEE(CibleAudit.DEMANDE),
  MISSION_ANNULEE(CibleAudit.MISSION),
  AVIS_MASQUE(CibleAudit.AVIS),
  MESSAGE_MASQUE(CibleAudit.MESSAGE),
  SIGNALEMENT_CLASSE(CibleAudit.MESSAGE),
  PAIEMENT_LIBERE(CibleAudit.PAIEMENT),
  PAIEMENT_REMBOURSE(CibleAudit.PAIEMENT);

  private final CibleAudit cible;

  ActionAudit(CibleAudit cible) {
    this.cible = cible;
  }

  public CibleAudit getCible() {
    return cible;
  }
}
