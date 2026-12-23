package fr.bahi27.app.paiement;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.DemandePaiement;
import fr.bahi27.domain.payment.DemandeTransfert;
import fr.bahi27.domain.payment.EtatCompteVersement;
import fr.bahi27.domain.payment.EvenementPaiement;
import fr.bahi27.domain.payment.Paiement;
import fr.bahi27.domain.payment.SessionLue;
import fr.bahi27.domain.payment.SessionPaiement;
import java.util.UUID;

/**
 * Profil dev seulement : le paiement est accepte sans redirection ni prestataire, pour developper
 * et tester le parcours complet, versement a l'artisan compris. Refuse au demarrage hors
 * developpement.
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

  /** Une session simulee est payee des son ouverture : elle n'est jamais relue. */
  @Override
  public SessionLue lireSession(String session) {
    throw new RegleMetierException("Aucune session a relire en simulation");
  }

  @Override
  public void expirerSession(String session) {
    // Rien a expirer : la session simulee est deja payee.
  }

  @Override
  public void rembourser(String paiementExterne, long montantCentimes, String cleIdempotence) {
    // Rien a rendre : aucun argent n'a ete encaisse.
  }

  @Override
  public EvenementPaiement lireEvenement(String corps, String signature) {
    throw new RegleMetierException("Aucun webhook en simulation");
  }

  @Override
  public String creerCompteVersement(Long profilArtisanId, String email, String cleIdempotence) {
    return "acct_simulation_" + profilArtisanId;
  }

  /** Aucune inscription a faire : l'artisan revient tout de suite sur la page de retour. */
  @Override
  public String lienActivation(String compteExterne, String urlRetour, String urlRafraichir) {
    return urlRetour;
  }

  @Override
  public EtatCompteVersement etatCompte(String compteExterne) {
    return EtatCompteVersement.ACTIF;
  }

  @Override
  public String transferer(DemandeTransfert demande, String cleIdempotence) {
    return "tr_simulation_" + demande.transfertId();
  }

  @Override
  public void annulerTransfert(String transfertExterne, long montantCentimes, String cle) {
    // Rien a reprendre : aucun argent n'a ete transfere.
  }
}
