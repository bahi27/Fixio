package fr.bahi27.application.payment;

import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.payment.EvenementPaiement;
import fr.bahi27.domain.payment.EvenementPaiementRepository;
import fr.bahi27.domain.payment.Paiement;
import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.PaiementMissionRepository;
import fr.bahi27.domain.payment.TypeEvenementPaiement;
import java.time.Instant;
import java.util.Optional;

/**
 * Webhooks du prestataire : signature verifiee par l'adaptateur, puis un seul traitement par
 * evenement, meme si le prestataire le livre plusieurs fois.
 */
public class ReceptionEvenementsPaiement {

  private final PaiementMissionRepository paiements;
  private final EvenementPaiementRepository evenements;
  private final Paiement prestataire;
  private final Transaction transaction;

  public ReceptionEvenementsPaiement(
      PaiementMissionRepository paiements,
      EvenementPaiementRepository evenements,
      Paiement prestataire,
      Transaction transaction) {
    this.paiements = paiements;
    this.evenements = evenements;
    this.prestataire = prestataire;
    this.transaction = transaction;
  }

  /** Vrai si l'evenement est traite pour la premiere fois. */
  public boolean recevoir(String corps, String signature) {
    EvenementPaiement evenement = prestataire.lireEvenement(corps, signature);
    return transaction.executer(
        () -> {
          Instant maintenant = Instant.now();
          if (!evenements.enregistrerSiNouveau(evenement.id(), evenement.type(), maintenant)) {
            return false;
          }
          if (evenement.type() != TypeEvenementPaiement.IGNORE) {
            concerne(evenement).ifPresent(paiement -> appliquer(evenement, paiement, maintenant));
          }
          return true;
        });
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

  private void appliquer(
      EvenementPaiement evenement, PaiementMission paiement, Instant maintenant) {
    switch (evenement.type()) {
      case PAYE -> paiement.confirmerPaye(evenement.paiementExterne(), maintenant);
      case REMBOURSE -> paiement.constaterRembourse(maintenant);
      case LITIGE -> paiement.signalerLitige(maintenant);
      case IGNORE -> {
        return;
      }
    }
    paiements.sauvegarder(paiement);
  }
}
