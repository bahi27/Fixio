package fr.bahi27.domain.user;

import java.util.Optional;

public interface UtilisateurRepository {

  Optional<Utilisateur> trouverParId(Long id);

  Optional<Utilisateur> trouverParEmail(String email);

  Utilisateur sauvegarder(Utilisateur utilisateur);
}
