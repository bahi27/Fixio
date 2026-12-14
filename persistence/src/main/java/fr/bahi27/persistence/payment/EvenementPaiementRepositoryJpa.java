package fr.bahi27.persistence.payment;

import fr.bahi27.domain.payment.EvenementPaiementRepository;
import fr.bahi27.domain.payment.TypeEvenementPaiement;
import java.time.Instant;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class EvenementPaiementRepositoryJpa implements EvenementPaiementRepository {

  private final EvenementPaiementSpringData springData;

  public EvenementPaiementRepositoryJpa(EvenementPaiementSpringData springData) {
    this.springData = springData;
  }

  /** Deux livraisons simultanees du meme evenement : une seule insere la ligne. */
  @Override
  @Transactional
  public boolean enregistrerSiNouveau(String id, TypeEvenementPaiement type, Instant recuLe) {
    return springData.inserer(id, type.name(), recuLe) == 1;
  }
}
