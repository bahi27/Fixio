package fr.bahi27.web.request;

import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.StatutDemande;
import java.time.Instant;

/**
 * Demande vue par un artisan. Volontairement sans client ni adresse : seuls la ville et le code
 * postal situent l'intervention. Un test verrouille la liste des champs.
 */
public record DemandeArtisanReponse(
    Long id,
    Long specialiteId,
    String precisionMetier,
    String titre,
    String description,
    Long budgetMinCentimes,
    Long budgetMaxCentimes,
    NiveauUrgence urgence,
    Instant dateInterventionSouhaitee,
    String ville,
    String codePostal,
    StatutDemande statut,
    Instant creeLe) {

  public static DemandeArtisanReponse depuis(Demande demande) {
    return new DemandeArtisanReponse(
        demande.getId(),
        demande.getSpecialiteId(),
        demande.getPrecisionMetier(),
        demande.getTitre(),
        demande.getDescription(),
        demande.getBudgetMinCentimes(),
        demande.getBudgetMaxCentimes(),
        demande.getUrgence(),
        demande.getDateInterventionSouhaitee(),
        demande.getVille(),
        demande.getCodePostal(),
        demande.getStatut(),
        demande.getCreeLe());
  }
}
