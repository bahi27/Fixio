package fr.bahi27.web.common;

import fr.bahi27.domain.common.LimiteDebit;
import fr.bahi27.domain.common.LimiteurDebit;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Compteurs en memoire, pour une seule instance de l'application : ils repartent de zero au
 * redemarrage et ne sont pas partages entre plusieurs serveurs.
 */
public class LimiteurDebitMemoire implements LimiteurDebit {

  private static final Duration INTERVALLE_NETTOYAGE = Duration.ofMinutes(1);

  private final Clock horloge;
  private final Map<Cle, Historique> historiques = new ConcurrentHashMap<>();
  private final AtomicReference<Instant> prochainNettoyage;

  public LimiteurDebitMemoire(Clock horloge) {
    this.horloge = horloge;
    this.prochainNettoyage = new AtomicReference<>(horloge.instant().plus(INTERVALLE_NETTOYAGE));
  }

  @Override
  public Optional<Duration> compter(LimiteDebit limite, String visiteur) {
    Instant maintenant = horloge.instant();
    nettoyerSiNecessaire(maintenant);
    AtomicReference<Duration> attente = new AtomicReference<>();
    historiques.compute(
        new Cle(limite.nom(), visiteur),
        (cle, existant) -> {
          Historique historique = existant == null ? new Historique(limite) : existant;
          attente.set(historique.compter(maintenant));
          return historique;
        });
    return Optional.ofNullable(attente.get());
  }

  int nombreDeVisiteursSuivis() {
    return historiques.size();
  }

  /** Sans ce menage, chaque nouvelle adresse resterait en memoire pour toujours. */
  private void nettoyerSiNecessaire(Instant maintenant) {
    Instant echeance = prochainNettoyage.get();
    if (maintenant.isBefore(echeance)
        || !prochainNettoyage.compareAndSet(echeance, maintenant.plus(INTERVALLE_NETTOYAGE))) {
      return;
    }
    for (Cle cle : historiques.keySet()) {
      historiques.computeIfPresent(
          cle, (memeCle, historique) -> historique.estVide(maintenant) ? null : historique);
    }
  }

  private record Cle(String limite, String visiteur) {}

  /**
   * Dates des requetes acceptees d'un visiteur ; toujours lu et modifie sous le verrou de sa cle.
   */
  private static final class Historique {

    private final LimiteDebit limite;
    private final Deque<Instant> acceptees = new ArrayDeque<>();

    private Historique(LimiteDebit limite) {
      this.limite = limite;
    }

    private Duration compter(Instant maintenant) {
      oublierLesAnciennes(maintenant);
      if (acceptees.size() >= limite.maximum()) {
        return Duration.between(maintenant, acceptees.peekFirst().plus(limite.fenetre()));
      }
      acceptees.addLast(maintenant);
      return null;
    }

    private boolean estVide(Instant maintenant) {
      oublierLesAnciennes(maintenant);
      return acceptees.isEmpty();
    }

    private void oublierLesAnciennes(Instant maintenant) {
      Instant debutFenetre = maintenant.minus(limite.fenetre());
      while (!acceptees.isEmpty() && !acceptees.peekFirst().isAfter(debutFenetre)) {
        acceptees.removeFirst();
      }
    }
  }
}
