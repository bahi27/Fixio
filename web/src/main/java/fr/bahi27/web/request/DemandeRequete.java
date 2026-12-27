package fr.bahi27.web.request;

import fr.bahi27.application.request.DemandeCommand;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.NiveauUrgence;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** Corps de creation et de modification d'une demande. Montants en centimes, budget facultatif. */
public record DemandeRequete(
    @NotNull(message = "La specialite est obligatoire") Long specialiteId,
    @NotNull(message = "L'adresse d'intervention est obligatoire") Long adresseId,
    @NotBlank(message = "Le titre est obligatoire") @Size(max = Demande.LONGUEUR_MAX_TITRE)
        String titre,
    @NotBlank(message = "La description est obligatoire")
        @Size(max = Demande.LONGUEUR_MAX_DESCRIPTION)
        String description,
    @Positive Long budgetMinCentimes,
    @Positive Long budgetMaxCentimes,
    @NotNull(message = "Le niveau d'urgence est obligatoire") NiveauUrgence urgence,
    @NotNull @Future(message = "La date d'intervention souhaitee doit etre dans le futur")
        Instant dateInterventionSouhaitee,
    String precisionMetier) {

  public DemandeCommand versCommande() {
    return new DemandeCommand(
        specialiteId,
        adresseId,
        titre,
        description,
        budgetMinCentimes,
        budgetMaxCentimes,
        urgence,
        dateInterventionSouhaitee,
        precisionMetier);
  }
}
