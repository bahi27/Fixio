package fr.bahi27.application.user;

import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.JetonRepository;
import fr.bahi27.domain.user.JetonService;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Jetons en memoire et jetons fabriques de facon previsible. */
public class FakeJetonRepository implements JetonRepository, JetonService {

  private final Map<String, Jeton> jetons = new LinkedHashMap<>();
  private long prochainJeton = 1;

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

  @Override
  public String generer() {
    return "jeton-" + prochainJeton++;
  }

  @Override
  public String empreinte(String jeton) {
    return "empreinte:" + jeton;
  }
}
