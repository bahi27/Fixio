package fr.bahi27.domain.common;

import java.time.Instant;

/**
 * Ligne du journal d'audit. Le detail est un texte court choisi par le code (un motif saisi par un
 * administrateur, par exemple) : jamais un mot de passe, un jeton ni le contenu d'un fichier.
 *
 * @param id nul tant que l'evenement n'est pas enregistre
 * @param acteurId nul pour une tache automatique
 */
public record EvenementAudit(
    Long id,
    Long acteurId,
    ActionAudit action,
    Long cibleId,
    String detail,
    String adresseIp,
    Instant creeLe) {

  public static final int LONGUEUR_MAX_DETAIL = 500;

  public EvenementAudit {
    if (action == null || creeLe == null) {
      throw new RegleMetierException("Un evenement d'audit exige une action et une date");
    }
    if (adresseIp != null && adresseIp.length() > Acteur.LONGUEUR_MAX_IP) {
      throw new RegleMetierException("Adresse IP invalide");
    }
    detail = normaliserDetail(detail);
  }

  /** Nouvel evenement, date de l'instant fourni. */
  public static EvenementAudit nouveau(
      Acteur acteur, ActionAudit action, Long cibleId, String detail, Instant maintenant) {
    return new EvenementAudit(
        null, acteur.utilisateurId(), action, cibleId, detail, acteur.adresseIp(), maintenant);
  }

  public CibleAudit cible() {
    return action.getCible();
  }

  private static String normaliserDetail(String detail) {
    if (detail == null || detail.isBlank()) {
      return null;
    }
    String nettoye = detail.trim();
    if (nettoye.length() > LONGUEUR_MAX_DETAIL) {
      return nettoye.substring(0, LONGUEUR_MAX_DETAIL);
    }
    return nettoye;
  }
}
