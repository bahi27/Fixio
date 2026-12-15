package fr.bahi27.application.payment;

import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.payment.CompteVersement;
import fr.bahi27.domain.payment.CompteVersementRepository;
import fr.bahi27.domain.payment.EtatCompteVersement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/** Comptes en memoire : chaque lecture rend une copie, comme une base. */
public class FakeCompteVersementRepository implements CompteVersementRepository {

  private final Map<Long, CompteVersement> comptes = new LinkedHashMap<>();
  private long suivant = 1;

  @Override
  public CompteVersement sauvegarder(CompteVersement compte) {
    Long id = compte.getId();
    if (id == null) {
      if (trouverParProfilArtisan(compte.getProfilArtisanId()).isPresent()) {
        throw new ConflitDeConcurrenceException("compte deja cree");
      }
      id = suivant++;
    }
    comptes.put(id, copie(compte, id));
    return copie(compte, id);
  }

  private static CompteVersement copie(CompteVersement c, Long id) {
    return new CompteVersement(
        id,
        c.getProfilArtisanId(),
        c.getCompteExterne(),
        c.getEtat(),
        c.getCreeLe(),
        c.getEtatLe());
  }

  @Override
  public Optional<CompteVersement> trouverParProfilArtisan(Long profilArtisanId) {
    return premier(c -> c.getProfilArtisanId().equals(profilArtisanId));
  }

  @Override
  public Optional<CompteVersement> trouverParCompteExterne(String compteExterne) {
    return premier(c -> c.getCompteExterne().equals(compteExterne));
  }

  @Override
  public PageResultat<CompteVersement> trouver(EtatCompteVersement etat, PageRequete page) {
    List<CompteVersement> retenus =
        comptes.values().stream().filter(c -> etat == null || c.getEtat() == etat).toList();
    return new PageResultat<>(retenus, retenus.size());
  }

  private Optional<CompteVersement> premier(Predicate<CompteVersement> critere) {
    return comptes.values().stream().filter(critere).findFirst().map(c -> copie(c, c.getId()));
  }
}
