package fr.bahi27.application.payment;

import fr.bahi27.domain.payment.EvenementPaiementRepository;
import fr.bahi27.domain.payment.TypeEvenementPaiement;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

public class FakeEvenementPaiementRepository implements EvenementPaiementRepository {

  private final Set<String> recus = new HashSet<>();

  @Override
  public boolean enregistrerSiNouveau(String id, TypeEvenementPaiement type, Instant recuLe) {
    return recus.add(id);
  }
}
