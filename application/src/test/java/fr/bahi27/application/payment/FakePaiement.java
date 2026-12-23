package fr.bahi27.application.payment;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.DemandePaiement;
import fr.bahi27.domain.payment.DemandeTransfert;
import fr.bahi27.domain.payment.EtatCompteVersement;
import fr.bahi27.domain.payment.EvenementPaiement;
import fr.bahi27.domain.payment.Paiement;
import fr.bahi27.domain.payment.PaiementRecu;
import fr.bahi27.domain.payment.PrestataireIndisponibleException;
import fr.bahi27.domain.payment.SessionLue;
import fr.bahi27.domain.payment.SessionPaiement;
import fr.bahi27.domain.payment.TypeEvenementPaiement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * Faux prestataire : retient les appels et refuse tout appel fait pendant une transaction. Un
 * evenement s'ecrit {@code id|TYPE|paiementId|externe}, suivi pour Connect de {@code
 * |compte|transfertExterne|transfertId} ; sa signature valide est {@code "signe"}. Un paiement recu
 * vaut {@link #montantPaye} dans {@link #devisePayee}.
 */
public class FakePaiement implements Paiement {

  public final List<DemandePaiement> ouvertures = new ArrayList<>();
  public final List<String> cles = new ArrayList<>();
  public final List<String> remboursements = new ArrayList<>();
  public final List<String> expirations = new ArrayList<>();
  public final Map<String, SessionLue.Etat> etatsSessions = new HashMap<>();
  public boolean actif = true;
  public boolean simulation;
  public boolean enPanne;
  public final List<String> comptes = new ArrayList<>();
  public final List<String> emails = new ArrayList<>();
  public final List<DemandeTransfert> transferts = new ArrayList<>();
  public final List<String> annulations = new ArrayList<>();
  public EtatCompteVersement etatCompte = EtatCompteVersement.ACTIF;
  public boolean transfertEnPanne;
  public long montantPaye = 45_000;
  public String devisePayee = "eur";
  public BooleanSupplier dansUneTransaction = () -> false;

  /** Joue pendant l'ouverture d'une session : un second clic qui arrive au meme moment. */
  public Runnable pendantOuverture = () -> {};

  /** Joue pendant la creation d'un compte : un second clic qui arrive au meme moment. */
  public Runnable pendantCreationCompte = () -> {};

  @Override
  public boolean actif() {
    return actif;
  }

  @Override
  public SessionPaiement ouvrir(DemandePaiement demande) {
    horsTransaction();
    ouvertures.add(demande);
    String id = "cs_" + ouvertures.size();
    Runnable second = pendantOuverture;
    pendantOuverture = () -> {};
    second.run();
    return new SessionPaiement(id, "https://paiement.test/" + id, simulation);
  }

  @Override
  public SessionLue lireSession(String session) {
    horsTransaction();
    panne(enPanne);
    SessionLue.Etat etat = etatsSessions.getOrDefault(session, SessionLue.Etat.OUVERTE);
    String url = etat == SessionLue.Etat.OUVERTE ? "https://paiement.test/" + session : null;
    PaiementRecu recu = etat == SessionLue.Etat.PAYEE ? recuDe(session) : null;
    return new SessionLue(session, etat, url, recu);
  }

  private PaiementRecu recuDe(String session) {
    int rang = Integer.parseInt(session.substring("cs_".length()));
    Long paiementId = ouvertures.get(rang - 1).paiementId();
    return new PaiementRecu(paiementId, session, "pi_" + session, montantPaye, devisePayee);
  }

  @Override
  public void expirerSession(String session) {
    horsTransaction();
    panne(enPanne);
    expirations.add(session);
    etatsSessions.put(session, SessionLue.Etat.EXPIREE);
  }

  @Override
  public void rembourser(String paiementExterne, long montantCentimes, String cleIdempotence) {
    horsTransaction();
    panne(enPanne);
    cles.add(cleIdempotence);
    remboursements.add(paiementExterne);
  }

  @Override
  public EvenementPaiement lireEvenement(String corps, String signature) {
    if (!"signe".equals(signature)) {
      throw new RegleMetierException("Signature invalide");
    }
    String[] champs = corps.split("\\|", -1);
    TypeEvenementPaiement type = TypeEvenementPaiement.valueOf(champs[1]);
    if (champs.length > 4) {
      return new EvenementPaiement(champs[0], type, connect(champs));
    }
    if (type == TypeEvenementPaiement.PAYE) {
      return EvenementPaiement.paye(
          champs[0],
          new PaiementRecu(
              nombre(champs[2]), "cs_evt", texte(champs[3]), montantPaye, devisePayee));
    }
    return new EvenementPaiement(champs[0], type, nombre(champs[2]), texte(champs[3]));
  }

  private static EvenementPaiement.Connect connect(String[] champs) {
    return new EvenementPaiement.Connect(texte(champs[4]), texte(champs[5]), nombre(champs[6]));
  }

  private static Long nombre(String champ) {
    return champ.isEmpty() ? null : Long.valueOf(champ);
  }

  private static String texte(String champ) {
    return champ.isEmpty() ? null : champ;
  }

  /** La meme cle rend le meme compte, comme l'idempotence du prestataire. */
  @Override
  public String creerCompteVersement(Long profilArtisanId, String email, String cleIdempotence) {
    horsTransaction();
    panne(enPanne);
    Runnable second = pendantCreationCompte;
    pendantCreationCompte = () -> {};
    second.run();
    cles.add(cleIdempotence);
    emails.add(email);
    comptes.add("acct_" + profilArtisanId);
    return "acct_" + profilArtisanId;
  }

  @Override
  public String lienActivation(String compteExterne, String urlRetour, String urlRafraichir) {
    horsTransaction();
    panne(enPanne);
    return "https://connect.test/" + compteExterne + "?retour=" + urlRetour;
  }

  @Override
  public EtatCompteVersement etatCompte(String compteExterne) {
    horsTransaction();
    panne(enPanne);
    return etatCompte;
  }

  @Override
  public String transferer(DemandeTransfert demande, String cleIdempotence) {
    horsTransaction();
    cles.add(cleIdempotence);
    panne(transfertEnPanne);
    transferts.add(demande);
    return "tr_" + demande.transfertId();
  }

  @Override
  public void annulerTransfert(String transfertExterne, long montantCentimes, String cle) {
    horsTransaction();
    panne(enPanne);
    cles.add(cle);
    annulations.add(transfertExterne);
  }

  private void horsTransaction() {
    if (dansUneTransaction.getAsBoolean()) {
      throw new IllegalStateException("Appel au prestataire pendant une transaction");
    }
  }

  private static void panne(boolean enPanne) {
    if (enPanne) {
      throw new PrestataireIndisponibleException("panne");
    }
  }
}
