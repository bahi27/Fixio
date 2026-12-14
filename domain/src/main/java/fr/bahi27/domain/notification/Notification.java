package fr.bahi27.domain.notification;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;

/**
 * Notification dans l'interface : un type et l'identifiant de sa cible, sans texte ni donnee
 * personnelle. Le site compose le libelle et le lien.
 */
public class Notification {

  private final Long id;
  private final Long utilisateurId;
  private final TypeNotification type;
  private final Long cibleId;
  private final Instant creeLe;
  private Instant lueLe;

  public static Notification nouvelle(
      Long utilisateurId, TypeNotification type, Long cibleId, Instant maintenant) {
    return new Notification(null, utilisateurId, type, cibleId, maintenant, null);
  }

  /** Reconstitue une notification deja enregistree. */
  public Notification(
      Long id,
      Long utilisateurId,
      TypeNotification type,
      Long cibleId,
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

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getLueLe() {
    return lueLe;
  }
}
