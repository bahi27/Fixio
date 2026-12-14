package fr.bahi27.app.paiement;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.DemandePaiement;
import fr.bahi27.domain.payment.EvenementPaiement;
import fr.bahi27.domain.payment.Paiement;
import fr.bahi27.domain.payment.SessionPaiement;
import java.util.UUID;

/**
 * Profil dev seulement : le paiement est accepte sans redirection ni prestataire, pour developper
 * et tester le parcours complet. Refuse au demarrage hors developpement.
 */
public class PaiementSimule implements Paiement {

  @Override
  public boolean actif() {
    return true;
  }

  @Override
  public SessionPaiement ouvrir(DemandePaiement demande) {
    return new SessionPaiement("simulation-" + UUID.randomUUID(), demande.urlRetour(), true);
  }

  @Override
  public void rembourser(String paiementExterne, long montantCentimes, String cleIdempotence) {
    // Rien a rendre : aucun argent n'a ete encaisse.
  }

  @Override
  public EvenementPaiement lireEvenement(String corps, String signature) {
    throw new RegleMetierException("Aucun webhook en simulation");
  }
}
