package fr.bahi27.application.user;

import fr.bahi27.domain.catalog.InvitationArtisanRepository;
import fr.bahi27.domain.user.JetonRepository;
import java.time.Instant;

/** Entretien : les jetons et les invitations perimes ne servent plus a rien, on les efface. */
public class NettoyageJetonService {

  private final JetonRepository jetonRepository;
  private final InvitationArtisanRepository invitationRepository;

  public NettoyageJetonService(
      JetonRepository jetonRepository, InvitationArtisanRepository invitationRepository) {
    this.jetonRepository = jetonRepository;
    this.invitationRepository = invitationRepository;
  }

  public void supprimerExpires() {
    Instant maintenant = Instant.now();
    jetonRepository.supprimerExpires(maintenant);
    invitationRepository.supprimerExpirees(maintenant);
  }
}
