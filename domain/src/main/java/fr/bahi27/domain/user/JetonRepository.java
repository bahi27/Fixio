package fr.bahi27.domain.user;

import java.time.Instant;
import java.util.Optional;

public interface JetonRepository {

  Jeton sauvegarder(Jeton jeton);

  Optional<Jeton> trouverParEmpreinte(String empreinte);

  void supprimerTousPourUtilisateur(Long utilisateurId);

  /** Deconnexion : le jeton presente ne vaut plus rien. */
  void supprimerParEmpreinte(String empreinte);

  /** Entretien : les jetons perimes ne servent plus a rien. */
  void supprimerExpires(Instant maintenant);
}
