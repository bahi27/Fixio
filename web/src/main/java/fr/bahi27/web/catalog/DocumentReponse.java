package fr.bahi27.web.catalog;

import fr.bahi27.domain.catalog.DocumentVerification;
import java.time.Instant;

/**
 * Description d'un document de verification, pour l'artisan qui l'a envoye et pour l'ADMIN : ni la
 * cle de stockage ni le contenu.
 */
public record DocumentReponse(
    Long id,
    String nomFichier,
    String typeMime,
    long tailleOctets,
    boolean assurance,
    Instant envoyeLe,
    Instant supprimerApres) {

  public static DocumentReponse depuis(DocumentVerification document) {
    return new DocumentReponse(
        document.getId(),
        document.getNomFichier(),
        document.getTypeMime(),
        document.getTailleOctets(),
        document.estAssurance(),
        document.getEnvoyeLe(),
        document.getSupprimerApres());
  }
}
