package fr.bahi27.domain.user;

import java.util.Optional;

public interface JetonRepository {

  Jeton sauvegarder(Jeton jeton);

  Optional<Jeton> trouverParEmpreinte(String empreinte);

  void supprimerTousPourUtilisateur(Long utilisateurId);
}
