package fr.bahi27.application.payment;

import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.payment.EtatCompteVersement;
import fr.bahi27.domain.payment.EvenementPaiement;
import fr.bahi27.domain.payment.EvenementPaiementRepository;
import fr.bahi27.domain.payment.Paiement;
import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.PaiementMissionRepository;
import fr.bahi27.domain.payment.StatutPaiement;
import fr.bahi27.domain.payment.TypeEvenementPaiement;
import java.time.Instant;
import java.util.Optional;

/**
 * Webhooks du prestataire : signature verifiee par l'adaptateur, puis un seul traitement par
 * evenement, meme si le prestataire le livre plusieurs fois. Chaque changement d'argent est
 * journalise. L'etat d'un compte d'artisan est relu chez le prestataire, hors transaction, plutot
 * que lu dans l'evenement, dont le format depend de la version du compte.
 */
public class ReceptionEvenementsPaiement {

  private final PaiementMissionRepository paiements;
  private final EvenementPaiementRepository evenements;
  private final Paiement prestataire;
  private final Transaction transaction;
  private final SequestreService.Versements versements;
  private final ConfirmationPaiements confirmation;

  public ReceptionEvenementsPaiement(
      PaiementMissionRepository paiements,
      EvenementPaiementRepository evenements,
      Paiement prestataire,
      Transaction transaction,
      SequestreService.Versements versements,
      ConfirmationPaiements confirmation) {
    this.paiements = paiements;
    this.evenements = evenements;
    this.prestataire = prestataire;
    this.transaction = transaction;
    this.versements = versements;
    this.confirmation = confirmation;
  }

  /** Premier traitement ou non, et paiement en trop a rembourser apres la transaction. */
  private record Traitement(boolean nouveau, Optional<Long> enTrop) {}

  /** Vrai si l'evenement est traite pour la premiere fois. */
  public boolean recevoir(String corps, String signature) {
    EvenementPaiement evenement = prestataire.lireEvenement(corps, signature);
    EtatCompteVersement etat = etatRelu(evenement);
    Traitement traitement = transaction.executer(() -> traiter(evenement, etat));
    traitement.enTrop().ifPresent(confirmation::rembourserSansEchouer);
    return traitement.nouveau();
  }

  private EtatCompteVersement etatRelu(EvenementPaiement evenement) {
    if (evenement.type() != TypeEvenementPaiement.COMPTE_MIS_A_JOUR
        || evenement.connect() == null) {
      return null;
    }
    return versements.comptes().relire(evenement.connect().compteExterne()).orElse(null);
  }

  private Traitement traiter(EvenementPaiement evenement, EtatCompteVersement etat) {
    Instant maintenant = Instant.now();
    if (!evenements.enregistrerSiNouveau(evenement.id(), evenement.type(), maintenant)) {
      return new Traitement(false, Optional.empty());
    }
    if (evenement.connect() != null) {
      appliquerConnect(evenement, etat);
    } else if (evenement.type() == TypeEvenementPaiement.PAYE && evenement.recu() != null) {
      return new Traitement(true, confirmation.appliquer(evenement.recu(), maintenant));
    } else if (evenement.type() != TypeEvenementPaiement.IGNORE) {
      concerne(evenement).ifPresent(paiement -> appliquer(evenement, paiement, maintenant));
    }
    return new Traitement(true, Optional.empty());
  }

  /** Comptes et transferts des artisans. */
  private void appliquerConnect(EvenementPaiement evenement, EtatCompteVersement etat) {
    EvenementPaiement.Connect connect = evenement.connect();
    switch (evenement.type()) {
      case COMPTE_MIS_A_JOUR -> versements.comptes().appliquerEtat(connect.compteExterne(), etat);
      case TRANSFERT_CREE ->
          versements.service().constaterCree(connect.transfertExterne(), connect.transfertId());
      case TRANSFERT_ANNULE ->
          versements.service().constaterAnnule(connect.transfertExterne(), connect.transfertId());
      default -> {
        // Les evenements de paiement ne portent pas de partie Connect.
      }
    }
  }

  private Optional<PaiementMission> concerne(EvenementPaiement evenement) {
    if (evenement.paiementId() != null) {
      return paiements.trouverParId(evenement.paiementId());
    }
    if (evenement.paiementExterne() != null) {
      return paiements.trouverParPaiementExterne(evenement.paiementExterne());
    }
    return Optional.empty();
  }

  /** Journalise seulement un vrai changement : un second evenement du meme fait ne compte pas. */
  private void appliquer(
      EvenementPaiement evenement, PaiementMission paiement, Instant maintenant) {
    StatutPaiement avant = paiement.getStatut();
    boolean litigeAvant = paiement.estEnLitige();
    ActionAudit action =
        switch (evenement.type()) {
          case REMBOURSE -> rembourser(paiement, maintenant);
          case LITIGE -> litige(paiement, maintenant);
          default -> null;
        };
    if (action == null
        || (paiement.getStatut() == avant && paiement.estEnLitige() == litigeAvant)) {
      return;
    }
    paiements.sauvegarder(paiement);
    versements
        .audit()
        .enregistrer(
            EvenementAudit.nouveau(Acteur.systeme(), action, paiement.getId(), null, maintenant));
  }

  /** Remboursement fait chez le prestataire : le transfert qui n'est pas parti est abandonne. */
  private ActionAudit rembourser(PaiementMission paiement, Instant maintenant) {
    if (paiement.estRemboursable()) {
      versements.service().abandonnerSiPossible(paiement.getId());
    }
    paiement.constaterRembourse(maintenant);
    return ActionAudit.PAIEMENT_REMBOURSE;
  }

  private static ActionAudit litige(PaiementMission paiement, Instant maintenant) {
    paiement.signalerLitige(maintenant);
    return ActionAudit.PAIEMENT_LITIGE;
  }
}
