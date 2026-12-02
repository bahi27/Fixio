package fr.bahi27.application.request;

/**
 * Resultat d'une acceptation : la mission est creee a partir de ce record, dans la meme
 * transaction.
 *
 * @param adresseId adresse d'intervention choisie par le client
 * @param artisanId identifiant du profil artisan retenu
 */
public record OffreAcceptee(
    Long offreId,
    Long demandeId,
    Long clientId,
    Long adresseId,
    Long artisanId,
    Long prixCentimes) {}
