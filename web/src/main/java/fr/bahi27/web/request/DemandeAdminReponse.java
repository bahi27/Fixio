package fr.bahi27.web.request;

import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.StatutDemande;
import java.time.Instant;

/**
 * Demande vue par l'ADMIN pour la moderation : son contenu et l'identifiant du client, jamais son
 * nom, son email ni l'adresse complete.
 */
public record DemandeAdminReponse(
    Long id,
    Long clientId,
    Long specialiteId,
    String precisionMetier,
    String codePostal,
    String ville,
    String titre,
    String description,
    Long budgetMinCentimes,
    Long budgetMaxCentimes,
    NiveauUrgence urgence,
    StatutDemande statut,
    boolean masquee,
    Instant creeLe) {

  public static DemandeAdminReponse depuis(Demande demande) {
    return new DemandeAdminReponse(
        demande.getId(),
        demande.getClientId(),
        demande.getSpecialiteId(),
        demande.getPrecisionMetier(),
        demande.getCodePostal(),
        demande.getVille(),
        demande.getTitre(),
        demande.getDescription(),
        demande.getBudgetMinCentimes(),
        demande.getBudgetMaxCentimes(),
        demande.getUrgence(),
        demande.getStatut(),
        demande.estMasquee(),
        demande.getCreeLe());
  }
}
