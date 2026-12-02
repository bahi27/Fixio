package fr.bahi27.web.request;

import fr.bahi27.application.request.OffreCommand;
import fr.bahi27.domain.request.Offre;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** Corps de proposition et de modification d'une offre. Prix en centimes. */
public record OffreRequete(
    @NotNull @Positive @Max(Offre.PRIX_MAX_CENTIMES) Long prixProposeCentimes,
    @Size(max = Offre.LONGUEUR_MAX_DESCRIPTION) String description,
    @NotNull @Positive Double dureeEstimeeHeures,
    @NotNull @Future Instant dateExpiration) {

  public OffreCommand versCommande() {
    return new OffreCommand(prixProposeCentimes, description, dureeEstimeeHeures, dateExpiration);
  }
}
