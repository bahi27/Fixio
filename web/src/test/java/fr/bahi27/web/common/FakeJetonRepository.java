package fr.bahi27.web.common;

import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.JetonRepository;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Jetons en memoire pour les tests de la couche web. */
public class FakeJetonRepository implements JetonRepository {

  private final Map<String, Jeton> jetons = new LinkedHashMap<>();

  @Override
  public Jeton sauvegarder(Jeton jeton) {
    jetons.put(jeton.getEmpreinte(), jeton);
    return jeton;
  }

  @Override
  public Optional<Jeton> trouverParEmpreinte(String empreinte) {
    return Optional.ofNullable(jetons.get(empreinte));
  }

  @Override
  public void supprimerTousPourUtilisateur(Long utilisateurId) {
    jetons.values().removeIf(jeton -> jeton.getUtilisateurId().equals(utilisateurId));
  }

  public int taille() {
    return jetons.size();
  }
}
