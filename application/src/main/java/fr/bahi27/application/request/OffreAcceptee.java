package fr.bahi27.application.request;

/**
 * Resultat d'une acceptation. En phase 4, la mission sera creee a partir de ce record, dans la meme
 * transaction que l'acceptation.
 *
 * @param artisanId identifiant du profil artisan retenu
 */
public record OffreAcceptee(
    Long offreId, Long demandeId, Long clientId, Long artisanId, Long prixCentimes) {}
