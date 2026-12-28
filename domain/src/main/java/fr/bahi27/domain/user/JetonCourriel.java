package fr.bahi27.domain.user;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;

/**
 * Jeton d'un lien envoye par courriel. Seule son empreinte est gardee ; il sert une fois, avant son
 * expiration.
 */
public class JetonCourriel {

  /** Meme message pour un jeton inconnu, expire ou deja utilise : rien n'est revele. */
  public static final String LIEN_INVALIDE = "Ce lien n'est plus valable";

  private final Long id;
  private final Long utilisateurId;
  private final UsageJeton usage;
  private final String empreinte;
  private final Instant creeLe;
  private final Instant expireLe;
  private final String emailCible;
  private Instant utiliseLe;

  public static JetonCourriel nouveau(
      Long utilisateurId, UsageJeton usage, String empreinte, Instant maintenant) {
    return new JetonCourriel(
        null, utilisateurId, usage, empreinte, maintenant, maintenant.plus(usage.validite()), null);
  }

  /** Le lien part a la nouvelle adresse ; elle ne remplace l'ancienne qu'une fois le lien suivi. */
  public static JetonCourriel pourNouvelEmail(
      Long utilisateurId, String emailCible, String empreinte, Instant maintenant) {
    UsageJeton usage = UsageJeton.CHANGEMENT_EMAIL;
    Instant expire = maintenant.plus(usage.validite());
    return new JetonCourriel(
        null, utilisateurId, usage, empreinte, maintenant, expire, null, emailCible);
  }

  /** Reconstitue un jeton sans adresse cible. */
  public JetonCourriel(
      Long id,
      Long utilisateurId,
      UsageJeton usage,
      String empreinte,
      Instant creeLe,
      Instant expireLe,
      Instant utiliseLe) {
    this(id, utilisateurId, usage, empreinte, creeLe, expireLe, utiliseLe, null);
  }

  /** Reconstitue un jeton deja enregistre. */
  public JetonCourriel(
      Long id,
      Long utilisateurId,
      UsageJeton usage,
      String empreinte,
      Instant creeLe,
      Instant expireLe,
      Instant utiliseLe,
      String emailCible) {
    if (utilisateurId == null || usage == null || empreinte == null || empreinte.isBlank()) {
      throw new RegleMetierException(
          "Un jeton de courriel exige un compte, un usage et une empreinte");
    }
    this.id = id;
    this.utilisateurId = utilisateurId;
    this.usage = usage;
    this.empreinte = empreinte;
    this.creeLe = creeLe;
    this.expireLe = expireLe;
    this.utiliseLe = utiliseLe;
    this.emailCible = emailCible;
  }

  /** Consomme le jeton pour cet usage, ou refuse avec le meme message dans tous les cas. */
  public void utiliser(UsageJeton attendu, Instant maintenant) {
    if (usage != attendu || utiliseLe != null || !maintenant.isBefore(expireLe)) {
      throw new RegleMetierException(LIEN_INVALIDE);
    }
    utiliseLe = maintenant;
  }

  public Long getId() {
    return id;
  }

  public Long getUtilisateurId() {
    return utilisateurId;
  }

  public UsageJeton getUsage() {
    return usage;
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

  public Instant getUtiliseLe() {
    return utiliseLe;
  }

  /** Nouvelle adresse demandee, pour un changement d'e-mail seulement. */
  public String getEmailCible() {
    return emailCible;
  }
}
