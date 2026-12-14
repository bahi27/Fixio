package fr.bahi27.app.paiement;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.DemandePaiement;
import fr.bahi27.domain.payment.EvenementPaiement;
import fr.bahi27.domain.payment.Paiement;
import fr.bahi27.domain.payment.SessionPaiement;

/** Aucun prestataire configure : les missions se deroulent sans paiement en ligne. */
public class PaiementInactif implements Paiement {

  static final String INACTIF = "Le paiement en ligne n'est pas active";

  @Override
  public boolean actif() {
    return false;
  }

  @Override
  public SessionPaiement ouvrir(DemandePaiement demande) {
    throw new RegleMetierException(INACTIF);
  }

  @Override
  public void rembourser(String paiementExterne, long montantCentimes, String cleIdempotence) {
    throw new RegleMetierException(INACTIF);
  }

  @Override
  public EvenementPaiement lireEvenement(String corps, String signature) {
    throw new RegleMetierException(INACTIF);
  }
}
