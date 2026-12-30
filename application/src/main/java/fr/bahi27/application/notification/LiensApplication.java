package fr.bahi27.application.notification;

import fr.bahi27.domain.common.RegleMetierException;

/**
 * Liens vers l'interface web places dans les emails. Le jeton voyage dans le fragment (#) : le
 * navigateur ne l'envoie jamais au serveur et ne le met pas dans l'en-tete Referer.
 */
public record LiensApplication(String base) {

  public LiensApplication {
    if (base == null || base.isBlank()) {
      throw new RegleMetierException("L'adresse de l'interface web est obligatoire");
    }
    base = base.strip().replaceAll("/+$", "");
  }

  public String confirmationEmail(String jeton) {
    return base + "/confirmation-email#jeton=" + jeton;
  }

  public String reinitialisation(String jeton) {
    return base + "/reinitialisation#jeton=" + jeton;
  }

  public String invitationArtisan(String jeton) {
    return base + "/invitation#jeton=" + jeton;
  }

  public String demandeClient(Long demandeId) {
    return base + "/demandes/" + demandeId;
  }

  public String demandeArtisan(Long demandeId) {
    return base + "/artisan/demandes/" + demandeId;
  }

  public String missionArtisan(Long missionId) {
    return base + "/artisan/missions/" + missionId;
  }

  public String missionClient(Long missionId) {
    return base + "/missions/" + missionId;
  }

  public String profilArtisan() {
    return base + "/artisan/profil";
  }

  public String preferences() {
    return base + "/compte";
  }

  /** Retour de l'inscription de l'artisan chez le prestataire de paiement. */
  public String versementsRetour() {
    return base + "/artisan/versements?retour=1";
  }

  /** Lien d'inscription expire : la page en demande un nouveau. */
  public String versementsRafraichir() {
    return base + "/artisan/versements?rafraichir=1";
  }
}
