package fr.bahi27.domain.payment;

import java.time.Instant;

/** Evenements deja traites : un webhook rejoue par le prestataire n'agit qu'une fois. */
public interface EvenementPaiementRepository {

  /** Enregistre l'evenement ; faux s'il etait deja enregistre. */
  boolean enregistrerSiNouveau(String id, TypeEvenementPaiement type, Instant recuLe);
}
