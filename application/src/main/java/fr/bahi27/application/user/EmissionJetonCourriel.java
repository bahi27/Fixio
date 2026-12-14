package fr.bahi27.application.user;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.user.JetonCourriel;
import fr.bahi27.domain.user.JetonCourrielRepository;
import fr.bahi27.domain.user.JetonService;
import fr.bahi27.domain.user.UsageJeton;
import java.time.Instant;

/**
 * Emet et consomme les jetons envoyes par email. Un seul jeton ouvert par compte et par usage ;
 * seule son empreinte est enregistree. A appeler dans la transaction du cas d'usage.
 */
public class EmissionJetonCourriel {

  private final JetonCourrielRepository jetonCourrielRepository;
  private final JetonService jetonService;

  public EmissionJetonCourriel(
      JetonCourrielRepository jetonCourrielRepository, JetonService jetonService) {
    this.jetonCourrielRepository = jetonCourrielRepository;
    this.jetonService = jetonService;
  }

  /** Renvoie le jeton en clair, a placer dans le lien de l'email et nulle part ailleurs. */
  public String emettre(Long utilisateurId, UsageJeton usage, Instant maintenant) {
    jetonCourrielRepository.invaliderOuverts(utilisateurId, usage, maintenant);
    String jeton = jetonService.generer();
    jetonCourrielRepository.sauvegarder(
        JetonCourriel.nouveau(utilisateurId, usage, jetonService.empreinte(jeton), maintenant));
    return jeton;
  }

  /** Meme refus quel que soit le motif : jeton inconnu, expire, deja utilise ou mauvais usage. */
  public JetonCourriel consommer(String jeton, UsageJeton usage, Instant maintenant) {
    if (jeton == null || jeton.isBlank()) {
      throw new RegleMetierException(JetonCourriel.LIEN_INVALIDE);
    }
    JetonCourriel trouve =
        jetonCourrielRepository
            .trouverParEmpreinte(jetonService.empreinte(jeton))
            .orElseThrow(() -> new RegleMetierException(JetonCourriel.LIEN_INVALIDE));
    trouve.utiliser(usage, maintenant);
    return jetonCourrielRepository.sauvegarder(trouve);
  }
}
