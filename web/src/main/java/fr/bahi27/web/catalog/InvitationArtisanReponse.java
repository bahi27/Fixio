package fr.bahi27.web.catalog;

import fr.bahi27.domain.catalog.InvitationArtisan;

/** Fiche preparee, montree a qui possede le lien. */
public record InvitationArtisanReponse(
    String numeroSiret,
    String telephone,
    String nomAffichage,
    String villeIntervention,
    Long specialiteId) {

  public static InvitationArtisanReponse depuis(InvitationArtisan invitation) {
    return new InvitationArtisanReponse(
        invitation.numeroSiret(),
        invitation.telephone(),
        invitation.nomAffichage(),
        invitation.villeIntervention(),
        invitation.specialiteId());
  }
}
