package fr.bahi27.application.user;

import fr.bahi27.domain.user.JetonCourriel;
import fr.bahi27.domain.user.JetonCourrielRepository;
import fr.bahi27.domain.user.UsageJeton;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Jetons de courriel en memoire. */
public class FakeJetonCourrielRepository implements JetonCourrielRepository {

  private final List<JetonCourriel> jetons = new ArrayList<>();
  private long prochainId = 1;

  @Override
  public JetonCourriel sauvegarder(JetonCourriel jeton) {
    JetonCourriel enregistre =
        new JetonCourriel(
            jeton.getId() == null ? prochainId++ : jeton.getId(),
            jeton.getUtilisateurId(),
            jeton.getUsage(),
            jeton.getEmpreinte(),
            jeton.getCreeLe(),
            jeton.getExpireLe(),
            jeton.getUtiliseLe(),
            jeton.getEmailCible());
    jetons.removeIf(j -> j.getId().equals(enregistre.getId()));
    jetons.add(enregistre);
    return enregistre;
  }

  @Override
  public Optional<JetonCourriel> trouverParEmpreinte(String empreinte) {
    return jetons.stream().filter(j -> j.getEmpreinte().equals(empreinte)).findFirst();
  }

  @Override
  public void invaliderOuverts(Long utilisateurId, UsageJeton usage, Instant maintenant) {
    List.copyOf(jetons).stream()
        .filter(j -> j.getUtilisateurId().equals(utilisateurId) && j.getUsage() == usage)
        .filter(j -> j.getUtiliseLe() == null)
        .forEach(j -> sauvegarder(utilise(j, maintenant)));
  }

  private static JetonCourriel utilise(JetonCourriel j, Instant maintenant) {
    return new JetonCourriel(
        j.getId(),
        j.getUtilisateurId(),
        j.getUsage(),
        j.getEmpreinte(),
        j.getCreeLe(),
        j.getExpireLe(),
        maintenant,
        j.getEmailCible());
  }

  @Override
  public void supprimerPourUtilisateur(Long utilisateurId) {
    jetons.removeIf(j -> j.getUtilisateurId().equals(utilisateurId));
  }

  public List<JetonCourriel> tous() {
    return List.copyOf(jetons);
  }
}
