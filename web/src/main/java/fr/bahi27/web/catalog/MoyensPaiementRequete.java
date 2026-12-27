package fr.bahi27.web.catalog;

import fr.bahi27.domain.catalog.MoyenPaiement;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Moyens de paiement acceptes par l'artisan : la liste remplace la precedente. */
public record MoyensPaiementRequete(
    @NotNull(message = "Les moyens de paiement sont obligatoires")
        List<@NotNull MoyenPaiement> moyensPaiement) {}
