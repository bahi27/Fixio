package fr.bahi27.application.user;

import fr.bahi27.domain.user.JetonRepository;
import java.time.Instant;

/** Entretien : les jetons perimes ne servent plus a rien, on les efface. */
public class NettoyageJetonService {

  private final JetonRepository jetonRepository;

  public NettoyageJetonService(JetonRepository jetonRepository) {
    this.jetonRepository = jetonRepository;
  }

  public void supprimerExpires() {
    jetonRepository.supprimerExpires(Instant.now());
  }
}
