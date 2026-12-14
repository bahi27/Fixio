package fr.bahi27.application.request;

import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.DemandeRepository;
import fr.bahi27.domain.request.OffreRepository;
import java.time.Duration;
import java.time.Instant;

/**
 * Annule les demandes publiees dont la date souhaitee est passee ou qui n'ont pas change depuis la
 * duree d'inactivite, par lots. Leurs offres en attente sont refusees, comme lors d'une annulation
 * par le client.
 */
public class ExpirationDemandeService {

  /** Un passage traite au plus ce nombre de demandes ; le suivant prend la suite. */
  public static final int TAILLE_LOT = 200;

  private final DemandeRepository demandeRepository;
  private final OffreRepository offreRepository;
  private final Transaction transaction;
  private final Duration inactivite;

  public ExpirationDemandeService(
      DemandeRepository demandeRepository,
      OffreRepository offreRepository,
      Transaction transaction,
      Duration inactivite) {
    this.demandeRepository = demandeRepository;
    this.offreRepository = offreRepository;
    this.transaction = transaction;
    this.inactivite = inactivite;
  }

  /** Rend le nombre de demandes expirees. Chaque demande a sa propre transaction. */
  public int expirerLesDemandesAnciennes() {
    Instant maintenant = Instant.now();
    Instant inchangeeDepuis = maintenant.minus(inactivite);
    int expirees = 0;
    for (Long id : demandeRepository.trouverIdsAExpirer(maintenant, inchangeeDepuis, TAILLE_LOT)) {
      if (expirer(id, maintenant, inchangeeDepuis)) {
        expirees++;
      }
    }
    return expirees;
  }

  /** Relue dans la transaction : une demande attribuee ou modifiee entre-temps est laissee. */
  private boolean expirer(Long demandeId, Instant maintenant, Instant inchangeeDepuis) {
    try {
      return transaction.executer(
          () -> {
            Demande demande = demandeRepository.trouverParId(demandeId).orElse(null);
            if (demande == null || !demande.estAExpirer(maintenant, inchangeeDepuis)) {
              return false;
            }
            demande.annuler(maintenant);
            demandeRepository.sauvegarder(demande);
            OffresEnAttente.refuser(offreRepository, demandeId, maintenant);
            return true;
          });
    } catch (ConflitDeConcurrenceException modifieeEntreTemps) {
      return false;
    }
  }
}
