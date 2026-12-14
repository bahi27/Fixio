package fr.bahi27.domain.payment;

/** EN_ATTENTE, puis PAYE (sequestre), puis LIBERE (du a l'artisan) ou REMBOURSE. */
public enum StatutPaiement {
  EN_ATTENTE,
  PAYE,
  LIBERE,
  REMBOURSE
}
