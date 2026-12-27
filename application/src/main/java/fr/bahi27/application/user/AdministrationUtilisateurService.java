package fr.bahi27.application.user;

import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.user.FiltreUtilisateurs;
import fr.bahi27.domain.user.JetonRepository;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.time.Instant;

/**
 * ADMIN : liste des comptes, suspension et reactivation. Une suspension revoque toutes les sessions
 * du compte dans la meme transaction que le changement de statut et le journal.
 */
public class AdministrationUtilisateurService {

  private final UtilisateurRepository utilisateurRepository;
  private final JetonRepository jetonRepository;
  private final Audit audit;
  private final Transaction transaction;

  public AdministrationUtilisateurService(
      UtilisateurRepository utilisateurRepository,
      JetonRepository jetonRepository,
      Audit audit,
      Transaction transaction) {
    this.utilisateurRepository = utilisateurRepository;
    this.jetonRepository = jetonRepository;
    this.audit = audit;
    this.transaction = transaction;
  }

  public PageResultat<Utilisateur> lister(FiltreUtilisateurs filtre, PageRequete page) {
    FiltreUtilisateurs effectif =
        filtre == null ? new FiltreUtilisateurs(null, null, null) : filtre;
    return transaction.executer(() -> utilisateurRepository.rechercher(effectif, page));
  }

  /** La fiche montre les coordonnees : chaque ouverture est inscrite au journal. */
  public Utilisateur consulter(Acteur administrateur, Long utilisateurId) {
    return transaction.executer(
        () -> {
          Utilisateur utilisateur = trouver(utilisateurId);
          journaliser(administrateur, ActionAudit.COMPTE_CONSULTE, utilisateurId, null);
          return utilisateur;
        });
  }

  /** Le motif, facultatif, ne va qu'au journal d'audit. */
  public Utilisateur suspendre(Acteur administrateur, Long utilisateurId, String motif) {
    return transaction.executer(
        () -> {
          Utilisateur utilisateur = trouver(utilisateurId);
          Instant maintenant = Instant.now();
          utilisateur.suspendre(maintenant);
          Utilisateur enregistre = utilisateurRepository.sauvegarder(utilisateur);
          jetonRepository.supprimerTousPourUtilisateur(utilisateurId);
          journaliser(administrateur, ActionAudit.UTILISATEUR_SUSPENDU, utilisateurId, motif);
          return enregistre;
        });
  }

  public Utilisateur reactiver(Acteur administrateur, Long utilisateurId) {
    return transaction.executer(
        () -> {
          Utilisateur utilisateur = trouver(utilisateurId);
          utilisateur.reactiver(Instant.now());
          Utilisateur enregistre = utilisateurRepository.sauvegarder(utilisateur);
          journaliser(administrateur, ActionAudit.UTILISATEUR_REACTIVE, utilisateurId, null);
          return enregistre;
        });
  }

  private Utilisateur trouver(Long utilisateurId) {
    return utilisateurRepository
        .trouverParId(utilisateurId)
        .orElseThrow(() -> new RessourceIntrouvableException("Utilisateur introuvable"));
  }

  private void journaliser(Acteur acteur, ActionAudit action, Long cibleId, String detail) {
    audit.enregistrer(EvenementAudit.avecMotif(acteur, action, cibleId, detail, Instant.now()));
  }
}
