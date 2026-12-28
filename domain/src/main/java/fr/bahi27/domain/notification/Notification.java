package fr.bahi27.domain.notification;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;

/**
 * Notification dans l'interface : un type, l'identifiant de sa cible et, pour une offre ou un
 * message, celui de cet objet. Ni texte ni donnee personnelle : le nom, le prix ou l'extrait sont
 * relus a l'affichage, avec les droits de celui qui lit.
 */
public class Notification {

  private final Long id;
  private final Long utilisateurId;
  private final TypeNotification type;
  private final Long cibleId;
  private final Long objetId;
  private final Instant creeLe;
  private Instant lueLe;

  public static Notification nouvelle(
      Long utilisateurId, TypeNotification type, Long cibleId, Instant maintenant) {
    return nouvelle(utilisateurId, type, cibleId, null, maintenant);
  }

  /** L'objet precis : l'offre recue ou le message ecrit. */
  public static Notification nouvelle(
      Long utilisateurId, TypeNotification type, Long cibleId, Long objetId, Instant maintenant) {
    return new Notification(null, utilisateurId, type, cibleId, objetId, maintenant, null);
  }

  /** Reconstitue une notification sans objet precis. */
  public Notification(
      Long id,
      Long utilisateurId,
      TypeNotification type,
      Long cibleId,
      Instant creeLe,
      Instant lueLe) {
    this(id, utilisateurId, type, cibleId, null, creeLe, lueLe);
  }

  /** Reconstitue une notification deja enregistree. */
  public Notification(
      Long id,
      Long utilisateurId,
      TypeNotification type,
      Long cibleId,
      Long objetId,
      Instant creeLe,
      Instant lueLe) {
    if (utilisateurId == null || type == null || cibleId == null) {
      throw new RegleMetierException(
          "Une notification exige un destinataire, un type et une cible");
    }
    this.id = id;
    this.utilisateurId = utilisateurId;
    this.type = type;
    this.cibleId = cibleId;
    this.objetId = objetId;
    this.creeLe = creeLe;
    this.lueLe = lueLe;
  }

  /** La premiere lecture compte ; les suivantes ne changent rien. */
  public void marquerLue(Instant maintenant) {
    if (lueLe == null) {
      lueLe = maintenant;
    }
  }

  public boolean estLue() {
    return lueLe != null;
  }

  public Long getId() {
    return id;
  }

  public Long getUtilisateurId() {
    return utilisateurId;
  }

  public TypeNotification getType() {
    return type;
  }

  public Long getCibleId() {
    return cibleId;
  }

  /** Offre ou message a l'origine de la notification ; absent pour les autres types. */
  public Long getObjetId() {
    return objetId;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getLueLe() {
    return lueLe;
  }
}
