package fr.bahi27.application.request;

import fr.bahi27.domain.common.Transaction;
import java.util.function.Supplier;

/**
 * Execute le cas d'usage tel quel et compte les appels ; l'atomicite est testee en persistence.
 * Sait si un cas d'usage est en cours, pour verifier qu'aucun appel externe n'a lieu dedans.
 */
public class TransactionDirecte implements Transaction {

  private int nombreAppels;
  private int profondeur;

  @Override
  public <T> T executer(Supplier<T> casUsage) {
    nombreAppels++;
    profondeur++;
    try {
      return casUsage.get();
    } finally {
      profondeur--;
    }
  }

  public int nombreAppels() {
    return nombreAppels;
  }

  public boolean enCours() {
    return profondeur > 0;
  }
}
