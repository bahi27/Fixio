package fr.bahi27.application.payment;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.DemandePaiement;
import fr.bahi27.domain.payment.DemandeTransfert;
import fr.bahi27.domain.payment.EtatCompteVersement;
import fr.bahi27.domain.payment.EvenementPaiement;
import fr.bahi27.domain.payment.Paiement;
import fr.bahi27.domain.payment.PrestataireIndisponibleException;
import fr.bahi27.domain.payment.SessionPaiement;
import fr.bahi27.domain.payment.TypeEvenementPaiement;
import java.util.ArrayList;
import java.util.List;

/**
 * Faux prestataire : retient les appels. Un evenement s'ecrit {@code id|TYPE|paiementId|externe},
 * suivi pour Connect de {@code |compte|ETAT|transfertExterne|transfertId} ; sa signature valide est
 * {@code "signe"}.
 */
public class FakePaiement implements Paiement {

  public final List<DemandePaiement> ouvertures = new ArrayList<>();
  public final List<String> cles = new ArrayList<>();
  public boolean actif = true;
  public boolean simulation;
  public boolean enPanne;
  public final List<String> comptes = new ArrayList<>();
  public final List<DemandeTransfert> transferts = new ArrayList<>();
  public final List<String> annulations = new ArrayList<>();
  public EtatCompteVersement etatCompte = EtatCompteVersement.ACTIF;
  public boolean transfertEnPanne;

  @Override
  public boolean actif() {
    return actif;
  }

  @Override
  public SessionPaiement ouvrir(DemandePaiement demande) {
    ouvertures.add(demande);
    String id = "cs_" + ouvertures.size();
    return new SessionPaiement(id, "https://paiement.test/" + id, simulation);
  }

  @Override
  public void rembourser(String paiementExterne, long montantCentimes, String cleIdempotence) {
    if (enPanne) {
      throw new PrestataireIndisponibleException("panne");
    }
    cles.add(cleIdempotence);
  }

  @Override
  public EvenementPaiement lireEvenement(String corps, String signature) {
    if (!"signe".equals(signature)) {
      throw new RegleMetierException("Signature invalide");
    }
    String[] champs = corps.split("\\|", -1);
    return new EvenementPaiement(
        champs[0],
        TypeEvenementPaiement.valueOf(champs[1]),
        nombre(champs[2]),
        texte(champs[3]),
        champs.length > 4 ? connect(champs) : null);
  }

  private static EvenementPaiement.Connect connect(String[] champs) {
    EtatCompteVersement etat = champs[5].isEmpty() ? null : EtatCompteVersement.valueOf(champs[5]);
    return new EvenementPaiement.Connect(
        texte(champs[4]), etat, texte(champs[6]), nombre(champs[7]));
  }

  private static Long nombre(String champ) {
    return champ.isEmpty() ? null : Long.valueOf(champ);
  }

  private static String texte(String champ) {
    return champ.isEmpty() ? null : champ;
  }

  @Override
  public String creerCompteVersement(Long profilArtisanId, String cleIdempotence) {
    panne(enPanne);
    cles.add(cleIdempotence);
    comptes.add("acct_" + profilArtisanId);
    return "acct_" + profilArtisanId;
  }

  @Override
  public String lienActivation(String compteExterne, String urlRetour, String urlRafraichir) {
    panne(enPanne);
    return "https://connect.test/" + compteExterne + "?retour=" + urlRetour;
  }

  @Override
  public EtatCompteVersement etatCompte(String compteExterne) {
    panne(enPanne);
    return etatCompte;
  }

  @Override
  public String transferer(DemandeTransfert demande, String cleIdempotence) {
    cles.add(cleIdempotence);
    panne(transfertEnPanne);
    transferts.add(demande);
    return "tr_" + demande.transfertId();
  }

  @Override
  public void annulerTransfert(String transfertExterne, long montantCentimes, String cle) {
    panne(enPanne);
    cles.add(cle);
    annulations.add(transfertExterne);
  }

  private static void panne(boolean enPanne) {
    if (enPanne) {
      throw new PrestataireIndisponibleException("panne");
    }
  }
}
