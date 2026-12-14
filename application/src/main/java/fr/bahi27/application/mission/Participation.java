package fr.bahi27.application.mission;

import fr.bahi27.domain.mission.Mission;

/**
 * Une mission et ses deux participants : le client (compte) et l'artisan (compte et profil).
 *
 * @param estClient vrai si la personne qui consulte est le client, faux si c'est l'artisan
 */
public record Participation(
    Mission mission,
    Long clientId,
    Long artisanUtilisateurId,
    Long profilArtisanId,
    boolean estClient) {

  /** Compte de l'autre participant, celui qui recoit les messages et notifications. */
  public Long autreParticipant() {
    return estClient ? artisanUtilisateurId : clientId;
  }

  /** Compte de la personne qui consulte. */
  public Long moi() {
    return estClient ? clientId : artisanUtilisateurId;
  }
}
