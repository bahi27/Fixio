package fr.bahi27.web.request;

import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.StatutDemande;
import java.time.Instant;

/**
 * Demande vue par son proprietaire ; masquee : retiree de la vue des artisans par la moderation.
 */
public record DemandeClientReponse(
    Long id,
    Long specialiteId,
    String precisionMetier,
    Long adresseId,
    String codePostal,
    String ville,
    String titre,
    String description,
    Long budgetMinCentimes,
    Long budgetMaxCentimes,
    NiveauUrgence urgence,
    Instant dateInterventionSouhaitee,
    StatutDemande statut,
    Instant creeLe,
    Instant modifieLe,
    boolean masquee) {

  public static DemandeClientReponse depuis(Demande demande) {
    return new DemandeClientReponse(
        demande.getId(),
        demande.getSpecialiteId(),
        demande.getPrecisionMetier(),
        demande.getAdresseId(),
        demande.getCodePostal(),
        demande.getVille(),
        demande.getTitre(),
        demande.getDescription(),
        demande.getBudgetMinCentimes(),
        demande.getBudgetMaxCentimes(),
        demande.getUrgence(),
        demande.getDateInterventionSouhaitee(),
        demande.getStatut(),
        demande.getCreeLe(),
        demande.getModifieLe(),
        demande.estMasquee());
  }
}
