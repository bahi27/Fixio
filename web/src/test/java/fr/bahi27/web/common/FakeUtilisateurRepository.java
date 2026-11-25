package fr.bahi27.web.common;

import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Repository en memoire pour les tests de la couche web. */
public class FakeUtilisateurRepository implements UtilisateurRepository {

  private final Map<Long, Utilisateur> utilisateurs = new HashMap<>();
  private long prochainId = 1;

  @Override
  public Utilisateur sauvegarder(Utilisateur utilisateur) {
    Long id = utilisateur.getId() != null ? utilisateur.getId() : prochainId++;
    Utilisateur enregistre =
        new Utilisateur(
            id,
            utilisateur.getEmail(),
            utilisateur.getMotDePasseHash(),
            utilisateur.getNom(),
            utilisateur.getPrenom(),
            utilisateur.getTelephone(),
            utilisateur.getRole(),
            utilisateur.getStatut(),
            utilisateur.getCreeLe(),
            utilisateur.getModifieLe());
    utilisateurs.put(id, enregistre);
    return enregistre;
  }

  @Override
  public Optional<Utilisateur> trouverParId(Long id) {
    return Optional.ofNullable(utilisateurs.get(id));
  }

  @Override
  public Optional<Utilisateur> trouverParEmail(String email) {
    return utilisateurs.values().stream()
        .filter(utilisateur -> utilisateur.getEmail().equals(email))
        .findFirst();
  }
}
