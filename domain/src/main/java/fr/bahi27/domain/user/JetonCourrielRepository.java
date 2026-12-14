package fr.bahi27.domain.user;

import java.time.Instant;
import java.util.Optional;

public interface JetonCourrielRepository {

  JetonCourriel sauvegarder(JetonCourriel jeton);

  Optional<JetonCourriel> trouverParEmpreinte(String empreinte);

  /** Marque utilises les jetons encore ouverts de ce compte pour cet usage. */
  void invaliderOuverts(Long utilisateurId, UsageJeton usage, Instant maintenant);

  /** Supprime tous les jetons du compte (suppression du compte). */
  void supprimerPourUtilisateur(Long utilisateurId);
}
