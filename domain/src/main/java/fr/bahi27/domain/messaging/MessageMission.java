package fr.bahi27.domain.messaging;

import fr.bahi27.domain.common.DetecteurCoordonnees;
import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;

/**
 * Message texte entre le client et l'artisan d'une mission. Sans piece jointe ni coordonnee. Un
 * participant signale un message de l'autre ; l'administrateur le masque ou classe le signalement.
 */
public class MessageMission {

  public static final int CONTENU_MAX = 1000;
  public static final String SANS_COORDONNEES =
      "Pas de telephone ni d'email dans les messages : ils figurent sur la fiche de la mission";
  public static final String CONTENU_SUPPRIME = "Message supprime";

  private final Long id;
  private final Long missionId;
  private final Long auteurId;
  private String contenu;
  private final Instant creeLe;
  private Instant signaleLe;
  private Instant classeLe;
  private Instant masqueLe;

  public static MessageMission ecrire(
      Long missionId, Long auteurId, String contenu, Instant maintenant) {
    String texte = contenu == null ? "" : contenu.strip();
    if (texte.isEmpty()) {
      throw new RegleMetierException("Le message est vide");
    }
    if (DetecteurCoordonnees.contientCoordonnees(texte)) {
      throw new RegleMetierException(SANS_COORDONNEES);
    }
    return new MessageMission(null, missionId, auteurId, texte, maintenant, null, null, null);
  }

  /** Reconstitue un message deja enregistre. */
  public MessageMission(
      Long id,
      Long missionId,
      Long auteurId,
      String contenu,
      Instant creeLe,
      Instant signaleLe,
      Instant classeLe,
      Instant masqueLe) {
    if (missionId == null || auteurId == null || contenu == null) {
      throw new RegleMetierException("Un message exige une mission, un auteur et un texte");
    }
    if (contenu.length() > CONTENU_MAX) {
      throw new RegleMetierException("Un message fait 1000 caracteres au plus");
    }
    this.id = id;
    this.missionId = missionId;
    this.auteurId = auteurId;
    this.contenu = contenu;
    this.creeLe = creeLe;
    this.signaleLe = signaleLe;
    this.classeLe = classeLe;
    this.masqueLe = masqueLe;
  }

  /**
   * Signale le message a l'administrateur. Signaler de nouveau, ou apres un classement, ne change
   * rien : l'administrateur ne revoit pas un message deja examine.
   */
  public void signaler(Long participantId, Instant maintenant) {
    if (auteurId.equals(participantId)) {
      throw new RegleMetierException("Vous ne pouvez pas signaler votre propre message");
    }
    if (signaleLe == null && classeLe == null) {
      signaleLe = maintenant;
    }
  }

  public void masquer(Instant maintenant) {
    if (masqueLe == null) {
      masqueLe = maintenant;
    }
  }

  /** Le signalement est examine et sans suite : le message reste visible. */
  public void classer(Instant maintenant) {
    if (!estEnAttenteDeModeration()) {
      throw new RegleMetierException("Ce message n'attend aucune moderation");
    }
    classeLe = maintenant;
  }

  /** Suppression du compte de l'auteur : son texte disparait, la conversation garde sa forme. */
  public void effacerContenu() {
    contenu = CONTENU_SUPPRIME;
  }

  public boolean estEnAttenteDeModeration() {
    return signaleLe != null && classeLe == null && masqueLe == null;
  }

  public boolean estMasque() {
    return masqueLe != null;
  }

  public Long getId() {
    return id;
  }

  public Long getMissionId() {
    return missionId;
  }

  public Long getAuteurId() {
    return auteurId;
  }

  public String getContenu() {
    return contenu;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getSignaleLe() {
    return signaleLe;
  }

  public Instant getClasseLe() {
    return classeLe;
  }

  public Instant getMasqueLe() {
    return masqueLe;
  }
}
