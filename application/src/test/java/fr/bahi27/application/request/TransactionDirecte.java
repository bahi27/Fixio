package fr.bahi27.application.request;

import fr.bahi27.domain.common.Transaction;
import java.util.function.Supplier;

/** Execute le cas d'usage tel quel et compte les appels ; l'atomicite est testee en persistence. */
public class TransactionDirecte implements Transaction {

  private int nombreAppels;

  @Override
  public <T> T executer(Supplier<T> casUsage) {
    nombreAppels++;
    return casUsage.get();
  }

  public int nombreAppels() {
    return nombreAppels;
  }
}
