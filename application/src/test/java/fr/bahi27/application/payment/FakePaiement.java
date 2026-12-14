package fr.bahi27.application.payment;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.DemandePaiement;
import fr.bahi27.domain.payment.EvenementPaiement;
import fr.bahi27.domain.payment.Paiement;
import fr.bahi27.domain.payment.PrestataireIndisponibleException;
import fr.bahi27.domain.payment.SessionPaiement;
import fr.bahi27.domain.payment.TypeEvenementPaiement;
import java.util.ArrayList;
import java.util.List;

/**
 * Faux prestataire : retient les appels. Un evenement s'ecrit {@code id|TYPE|paiementId|externe} et
 * sa signature valide est {@code "signe"}.
 */
public class FakePaiement implements Paiement {

  public final List<DemandePaiement> ouvertures = new ArrayList<>();
  public final List<String> cles = new ArrayList<>();
  public boolean actif = true;
  public boolean simulation;
  public boolean enPanne;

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
    Long paiementId = champs[2].isEmpty() ? null : Long.valueOf(champs[2]);
    String externe = champs[3].isEmpty() ? null : champs[3];
    return new EvenementPaiement(
        champs[0], TypeEvenementPaiement.valueOf(champs[1]), paiementId, externe);
  }
}
