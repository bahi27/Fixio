package fr.bahi27.domain.review;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;

/**
 * Avis d'un client sur l'artisan d'une mission terminee : une note de 1 a 5 et un commentaire court
 * facultatif. Un seul avis par mission ; l'administrateur peut le masquer.
 */
public class Avis {

  public static final int NOTE_MIN = 1;
  public static final int NOTE_MAX = 5;
  public static final int COMMENTAIRE_MAX = 500;

  private final Long id;
  private final Long missionId;
  private final Long profilArtisanId;
  private final Long clientId;
  private final int note;
  private String commentaire;
  private final Instant creeLe;
  private Instant masqueLe;

  public static Avis deposer(
      Long missionId,
      Long profilArtisanId,
      Long clientId,
      int note,
      String commentaire,
      Instant maintenant) {
    return new Avis(
        null, missionId, profilArtisanId, clientId, note, nettoyer(commentaire), maintenant, null);
  }

  /** Reconstitue un avis deja enregistre. */
  public Avis(
      Long id,
      Long missionId,
      Long profilArtisanId,
      Long clientId,
      int note,
      String commentaire,
      Instant creeLe,
      Instant masqueLe) {
    if (missionId == null || profilArtisanId == null || clientId == null) {
      throw new RegleMetierException("Un avis exige une mission, un artisan et un client");
    }
    if (note < NOTE_MIN || note > NOTE_MAX) {
      throw new RegleMetierException("La note va de 1 a 5");
    }
    if (commentaire != null && commentaire.length() > COMMENTAIRE_MAX) {
      throw new RegleMetierException("Le commentaire fait 500 caracteres au plus");
    }
    this.id = id;
    this.missionId = missionId;
    this.profilArtisanId = profilArtisanId;
    this.clientId = clientId;
    this.note = note;
    this.commentaire = commentaire;
    this.creeLe = creeLe;
    this.masqueLe = masqueLe;
  }

  private static String nettoyer(String commentaire) {
    if (commentaire == null || commentaire.isBlank()) {
      return null;
    }
    return commentaire.strip();
  }

  /** Masquer deux fois ne change rien : la premiere date reste. */
  public void masquer(Instant maintenant) {
    if (masqueLe == null) {
      masqueLe = maintenant;
    }
  }

  /** Suppression du compte du client : la note reste, anonyme ; son texte disparait. */
  public void retirerCommentaire() {
    commentaire = null;
  }

  public boolean estVisible() {
    return masqueLe == null;
  }

  public Long getId() {
    return id;
  }

  public Long getMissionId() {
    return missionId;
  }

  public Long getProfilArtisanId() {
    return profilArtisanId;
  }

  public Long getClientId() {
    return clientId;
  }

  public int getNote() {
    return note;
  }

  public String getCommentaire() {
    return commentaire;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getMasqueLe() {
    return masqueLe;
  }
}
