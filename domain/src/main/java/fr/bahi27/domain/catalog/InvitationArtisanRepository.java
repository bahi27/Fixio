package fr.bahi27.domain.catalog;

import java.time.Instant;
import java.util.Optional;

/** Invitations en attente : une seule par SIRET, effacee des qu'elle est acceptee ou expiree. */
public interface InvitationArtisanRepository {

  InvitationArtisan sauvegarder(InvitationArtisan invitation);

  Optional<InvitationArtisan> trouverParEmpreinte(String empreinte);

  void supprimerParSiret(String numeroSiret);

  void supprimerExpirees(Instant maintenant);
}
