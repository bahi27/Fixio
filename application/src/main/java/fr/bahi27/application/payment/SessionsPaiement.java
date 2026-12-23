package fr.bahi27.application.payment;

import fr.bahi27.application.mission.Participation;
import fr.bahi27.application.mission.ParticipationMission;
import fr.bahi27.application.notification.LiensApplication;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.payment.DemandePaiement;
import fr.bahi27.domain.payment.Paiement;
import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.PaiementMissionRepository;
import fr.bahi27.domain.payment.PrestataireIndisponibleException;
import fr.bahi27.domain.payment.SessionLue;
import fr.bahi27.domain.payment.SessionPaiement;
import fr.bahi27.domain.payment.StatutPaiement;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Page de paiement du client. Avant d'en ouvrir une, la precedente est relue chez le prestataire :
 * payee, elle est appliquee ; ouverte, elle est rendue ; expiree seulement, une autre s'ouvre. Le
 * navigateur ne decide jamais qu'un paiement est fait. Appels au prestataire hors transaction.
 */
public class SessionsPaiement {

  static final String CONFIRMATION_EN_COURS =
      "Paiement en cours de confirmation. Ne payez pas une seconde fois.";

  private static final System.Logger JOURNAL = System.getLogger(SessionsPaiement.class.getName());

  private final PaiementMissionRepository paiements;
  private final ParticipationMission participation;
  private final Paiement prestataire;
  private final Transaction transaction;
  private final LiensApplication liens;
  private final ConfirmationPaiements confirmation;
  private final Audit audit;

  public SessionsPaiement(
      PaiementMissionRepository paiements,
      ParticipationMission participation,
      Paiement prestataire,
      Transaction transaction,
      LiensApplication liens,
      ConfirmationPaiements confirmation,
      Audit audit) {
    this.paiements = paiements;
    this.participation = participation;
    this.prestataire = prestataire;
    this.transaction = transaction;
    this.liens = liens;
    this.confirmation = confirmation;
    this.audit = audit;
  }

  /** Rend la page ou envoyer le client ; payee vaut vrai si le paiement est deja recu. */
  public SessionPaiement payer(Long clientId, Long missionId) {
    if (!prestataire.actif()) {
      throw new RegleMetierException(SequestreService.INDISPONIBLE);
    }
    PaiementMission paiement = transaction.executer(() -> aPayer(clientId, missionId));
    String precedente = paiement.getSessionExterne();
    if (precedente != null) {
      Optional<SessionPaiement> reprise = reprendre(paiement, prestataire.lireSession(precedente));
      if (reprise.isPresent()) {
        return reprise.get();
      }
    }
    return ouvrir(clientId, paiement, precedente);
  }

  private PaiementMission aPayer(Long clientId, Long missionId) {
    Participation sienne = participation.duClient(clientId, missionId);
    if (!sienne.mission().estActive()) {
      throw new RegleMetierException(SequestreService.NON_ACTIVE);
    }
    Optional<PaiementMission> existant = paiements.trouverParMission(missionId);
    if (existant.isPresent()) {
      if (existant.get().getStatut() != StatutPaiement.EN_ATTENTE) {
        throw new RegleMetierException(PaiementMission.DEJA_PAYE);
      }
      return existant.get();
    }
    return paiements.sauvegarder(
        PaiementMission.demander(
            missionId,
            clientId,
            sienne.profilArtisanId(),
            sienne.mission().getPrixFinalCentimes(),
            Instant.now()));
  }

  /** Vide si une nouvelle session doit s'ouvrir. */
  private Optional<SessionPaiement> reprendre(PaiementMission paiement, SessionLue lue) {
    return switch (lue.etat()) {
      case OUVERTE -> Optional.of(new SessionPaiement(lue.id(), lue.url(), false));
      case EN_COURS -> throw new RegleMetierException(CONFIRMATION_EN_COURS);
      case EXPIREE -> Optional.empty();
      case PAYEE -> appliquer(paiement, lue);
    };
  }

  /** Une session payee d'un montant inattendu est remboursee : le client doit encore payer. */
  private Optional<SessionPaiement> appliquer(PaiementMission paiement, SessionLue lue) {
    confirmation.confirmer(lue.recu());
    PaiementMission relu =
        transaction.executer(() -> paiements.trouverParId(paiement.getId()).orElseThrow());
    if (relu.getStatut() == StatutPaiement.EN_ATTENTE) {
      return Optional.empty();
    }
    return Optional.of(new SessionPaiement(lue.id(), pageRetour(paiement), true));
  }

  /**
   * Deux clics simultanes ouvrent chacun une session, mais une seule est retenue : l'autre est
   * expiree avant que son adresse soit donnee, et le clic perdant reprend la session retenue.
   */
  private SessionPaiement ouvrir(Long clientId, PaiementMission paiement, String precedente) {
    SessionPaiement session = prestataire.ouvrir(demande(paiement));
    boolean retenue = transaction.executer(() -> retenir(paiement.getId(), precedente, session));
    if (retenue) {
      return session;
    }
    prestataire.expirerSession(session.id());
    return payer(clientId, paiement.getMissionId());
  }

  private DemandePaiement demande(PaiementMission paiement) {
    return new DemandePaiement(
        paiement.getId(),
        paiement.getMontantCentimes(),
        "Mission n° " + paiement.getMissionId(),
        pageRetour(paiement),
        liens.missionClient(paiement.getMissionId()));
  }

  private String pageRetour(PaiementMission paiement) {
    return liens.missionClient(paiement.getMissionId()) + "?paiement=retour";
  }

  /** Faux si un autre clic a deja enregistre sa session. La simulation revient deja payee. */
  private boolean retenir(Long paiementId, String precedente, SessionPaiement session) {
    PaiementMission paiement = paiements.trouverParId(paiementId).orElseThrow();
    if (paiement.getStatut() != StatutPaiement.EN_ATTENTE
        || !Objects.equals(paiement.getSessionExterne(), precedente)) {
      return false;
    }
    paiement.ouvrirSession(session.id());
    if (session.payee()) {
      Instant maintenant = Instant.now();
      paiement.confirmerPaye(session.id(), maintenant);
      audit.enregistrer(
          EvenementAudit.nouveau(
              Acteur.systeme(), ActionAudit.PAIEMENT_RECU, paiementId, null, maintenant));
    }
    paiements.sauvegarder(paiement);
    return true;
  }

  /**
   * Retour du client : la session est relue chez le prestataire, sans attendre le webhook. Si le
   * prestataire ne repond pas, le webhook confirmera plus tard.
   */
  public void verifierRetour(Long clientId, Long missionId) {
    Optional<String> session = transaction.executer(() -> sessionEnAttente(clientId, missionId));
    if (session.isEmpty() || !prestataire.actif()) {
      return;
    }
    try {
      SessionLue lue = prestataire.lireSession(session.get());
      if (lue.etat() == SessionLue.Etat.PAYEE) {
        confirmation.confirmer(lue.recu());
      }
    } catch (PrestataireIndisponibleException panne) {
      JOURNAL.log(System.Logger.Level.WARNING, "Retour de paiement : session illisible");
    }
  }

  /** Mission d'autrui : introuvable. Rien a relire si le paiement n'attend plus. */
  private Optional<String> sessionEnAttente(Long clientId, Long missionId) {
    participation.duClient(clientId, missionId);
    return paiements
        .trouverParMission(missionId)
        .filter(paiement -> paiement.getStatut() == StatutPaiement.EN_ATTENTE)
        .map(PaiementMission::getSessionExterne);
  }
}
