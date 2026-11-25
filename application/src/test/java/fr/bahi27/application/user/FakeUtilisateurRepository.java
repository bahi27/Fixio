package fr.bahi27.application.user;

import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Repository en memoire : les tests de service n'ont pas besoin de base. */
public class FakeUtilisateurRepository implements UtilisateurRepository {

  private final Map<Long, Utilisateur> utilisateurs = new LinkedHashMap<>();
  private long prochainId = 1;

  @Override
  public Optional<Utilisateur> trouverParId(Long id) {
    return Optional.ofNullable(utilisateurs.get(id));
  }

  @Override
  public Optional<Utilisateur> trouverParEmail(String email) {
    if (email == null) {
      return Optional.empty();
    }
    String recherche = email.trim().toLowerCase(Locale.ROOT);
    return utilisateurs.values().stream()
        .filter(utilisateur -> utilisateur.getEmail().equals(recherche))
        .findFirst();
  }

  @Override
  public Utilisateur sauvegarder(Utilisateur utilisateur) {
    Long id = utilisateur.getId() == null ? prochainId++ : utilisateur.getId();
    Utilisateur enregistre = copierAvecId(utilisateur, id);
    utilisateurs.put(id, enregistre);
    return enregistre;
  }

  public void ajouter(Utilisateur utilisateur) {
    sauvegarder(utilisateur);
  }

  public Utilisateur retrouver(Long id) {
    return utilisateurs.get(id);
  }

  private static Utilisateur copierAvecId(Utilisateur utilisateur, Long id) {
    return new Utilisateur(
        id,
        utilisateur.getEmail(),
        utilisateur.getMotDePasseHash(),
        utilisateur.getNom(),
        utilisateur.getPrenom(),
        utilisateur.getTelephone(),
        utilisateur.getRole(),
        utilisateur.getStatut(),
        utilisateur.getCreeLe(),
        utilisateur.getModifieLe(),
        utilisateur.getNbEchecsConnexion(),
        utilisateur.getVerrouilleJusqua());
  }
}
