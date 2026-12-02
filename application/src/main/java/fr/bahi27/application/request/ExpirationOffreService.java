package fr.bahi27.application.request;

import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.OffreRepository;
import java.time.Instant;

/** Passe a EXPIREE les offres en attente dont la date est depassee, par lots. */
public class ExpirationOffreService {

  /** Un passage traite au plus ce nombre d'offres ; le suivant prend la suite. */
  public static final int TAILLE_LOT = 500;

  private final OffreRepository offreRepository;
  private final Transaction transaction;

  public ExpirationOffreService(OffreRepository offreRepository, Transaction transaction) {
    this.offreRepository = offreRepository;
    this.transaction = transaction;
  }

  /** Rend le nombre d'offres expirees. Chaque offre a sa propre transaction. */
  public int expirerLesOffresEchues() {
    Instant maintenant = Instant.now();
    int expirees = 0;
    for (Offre offre : offreRepository.trouverEnAttenteExpirees(maintenant, TAILLE_LOT)) {
      if (expirer(offre.getId(), maintenant)) {
        expirees++;
      }
    }
    return expirees;
  }

  /**
   * L'offre est relue dans la transaction : si elle a ete acceptee ou retiree entre-temps, elle
   * n'est plus a expirer. Un conflit de version signifie la meme chose.
   */
  private boolean expirer(Long offreId, Instant maintenant) {
    try {
      return transaction.executer(
          () -> {
            Offre offre = offreRepository.trouverParId(offreId).orElse(null);
            if (offre == null || !offre.estEnAttente() || !offre.estExpiree(maintenant)) {
              return false;
            }
            offre.expirer(maintenant);
            offreRepository.sauvegarder(offre);
            return true;
          });
    } catch (ConflitDeConcurrenceException modifieeEntreTemps) {
      return false;
    }
  }
}
