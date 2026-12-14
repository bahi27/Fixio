package fr.bahi27.application.review;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.review.Avis;
import fr.bahi27.domain.review.AvisRepository;
import fr.bahi27.domain.review.NoteArtisan;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Avis en memoire ; refuse un second avis sur la meme mission, comme la contrainte en base. */
public class FakeAvisRepository implements AvisRepository {

  private final List<Avis> avis = new ArrayList<>();
  private long prochainId = 1;

  @Override
  public Avis sauvegarder(Avis nouveau) {
    if (nouveau.getId() == null) {
      if (trouverParMission(nouveau.getMissionId()).isPresent()) {
        throw new RegleMetierException("Vous avez deja donne votre avis sur cette mission");
      }
      Avis copie = copie(nouveau, prochainId++);
      avis.add(copie);
      return copie;
    }
    avis.removeIf(a -> a.getId().equals(nouveau.getId()));
    avis.add(copie(nouveau, nouveau.getId()));
    return nouveau;
  }

  @Override
  public Optional<Avis> trouverParId(Long id) {
    return avis.stream().filter(a -> a.getId().equals(id)).findFirst();
  }

  @Override
  public Optional<Avis> trouverParMission(Long missionId) {
    return avis.stream().filter(a -> a.getMissionId().equals(missionId)).findFirst();
  }

  @Override
  public PageResultat<Avis> trouverVisiblesParArtisan(Long profilArtisanId, PageRequete page) {
    return page(a -> a.getProfilArtisanId().equals(profilArtisanId) && a.estVisible(), page);
  }

  @Override
  public PageResultat<Avis> trouverTous(PageRequete page) {
    return page(a -> true, page);
  }

  @Override
  public NoteArtisan noteDe(Long profilArtisanId) {
    List<Avis> visibles =
        avis.stream()
            .filter(a -> a.getProfilArtisanId().equals(profilArtisanId) && a.estVisible())
            .toList();
    if (visibles.isEmpty()) {
      return NoteArtisan.AUCUN_AVIS;
    }
    double moyenne = visibles.stream().mapToInt(Avis::getNote).average().orElse(0);
    return new NoteArtisan(moyenne, visibles.size());
  }

  @Override
  public List<Avis> trouverParClient(Long clientId) {
    return avis.stream().filter(a -> a.getClientId().equals(clientId)).toList();
  }

  private PageResultat<Avis> page(Predicate<Avis> filtre, PageRequete page) {
    List<Avis> trouves =
        avis.stream().filter(filtre).sorted(Comparator.comparing(Avis::getId).reversed()).toList();
    List<Avis> morceau =
        trouves.stream().skip((long) page.numero() * page.taille()).limit(page.taille()).toList();
    return new PageResultat<>(morceau, trouves.size());
  }

  private static Avis copie(Avis a, Long id) {
    return new Avis(
        id,
        a.getMissionId(),
        a.getProfilArtisanId(),
        a.getClientId(),
        a.getNote(),
        a.getCommentaire(),
        a.getCreeLe(),
        a.getMasqueLe());
  }
}
