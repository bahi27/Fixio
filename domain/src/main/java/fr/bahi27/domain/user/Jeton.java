package fr.bahi27.domain.user;

import java.time.Instant;

/** Jeton d'authentification stocke sous forme d'empreinte, jamais en clair. */
public class Jeton {

  private final Long id;
  private final Long utilisateurId;
  private final String empreinte;
  private final Instant creeLe;
  private final Instant expireLe;
  private Instant revoqueLe;

  public Jeton(Long utilisateurId, String empreinte, Instant creeLe, Instant expireLe) {
    this(null, utilisateurId, empreinte, creeLe, expireLe, null);
  }

  /** Reconstitue un jeton deja enregistre. */
  public Jeton(
      Long id,
      Long utilisateurId,
      String empreinte,
      Instant creeLe,
      Instant expireLe,
      Instant revoqueLe) {
    this.id = id;
    this.utilisateurId = utilisateurId;
    this.empreinte = empreinte;
    this.creeLe = creeLe;
    this.expireLe = expireLe;
    this.revoqueLe = revoqueLe;
  }

  /** Un jeton revoque ou expire n'ouvre plus aucune porte. */
  public boolean estValide(Instant maintenant) {
    return revoqueLe == null && maintenant.isBefore(expireLe);
  }

  public void revoquer(Instant maintenant) {
    this.revoqueLe = maintenant;
  }

  public Long getId() {
    return id;
  }

  public Long getUtilisateurId() {
    return utilisateurId;
  }

  public String getEmpreinte() {
    return empreinte;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getExpireLe() {
    return expireLe;
  }

  public Instant getRevoqueLe() {
    return revoqueLe;
  }
}
