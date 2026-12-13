package fr.bahi27.domain.common;

/**
 * Auteur d'une action journalisee : l'utilisateur connecte et l'adresse IP d'ou il agit.
 *
 * @param utilisateurId nul pour une tache automatique
 * @param adresseIp nulle pour une tache automatique
 */
public record Acteur(Long utilisateurId, String adresseIp) {

  /** Longueur d'une adresse IPv6 complete ecrite en texte. */
  public static final int LONGUEUR_MAX_IP = 45;

  public Acteur {
    if (adresseIp != null && adresseIp.length() > LONGUEUR_MAX_IP) {
      throw new RegleMetierException("Adresse IP invalide");
    }
  }

  /** Les taches planifiees agissent sans utilisateur ni adresse. */
  public static Acteur systeme() {
    return new Acteur(null, null);
  }
}
