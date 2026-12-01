package fr.bahi27.persistence.common;

import fr.bahi27.domain.common.Transaction;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Transaction Spring derriere le port du domaine. La propagation par defaut (REQUIRED) fait
 * rejoindre une transaction deja ouverte ; toute exception annule l'ensemble.
 */
@Component
public class TransactionSpring implements Transaction {

  private final TransactionTemplate transactionTemplate;

  public TransactionSpring(PlatformTransactionManager gestionnaireTransactions) {
    this.transactionTemplate = new TransactionTemplate(gestionnaireTransactions);
  }

  @Override
  public <T> T executer(Supplier<T> casUsage) {
    return transactionTemplate.execute(statut -> casUsage.get());
  }
}
