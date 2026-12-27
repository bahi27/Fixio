package fr.bahi27.application.catalog;

import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.catalog.SpecialiteRepository;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Repository en memoire : les tests de service n'ont pas besoin de base. */
public class FakeSpecialiteRepository implements SpecialiteRepository {

  private final Map<Long, Specialite> specialites = new LinkedHashMap<>();
  private long prochainId = 1;

  @Override
  public PageResultat<Specialite> trouverTous(PageRequete page) {
    return PaginationEnMemoire.extraire(new ArrayList<>(specialites.values()), page);
  }

  @Override
  public PageResultat<Specialite> trouverParCategorie(Long categorieId, PageRequete page) {
    List<Specialite> filtrees =
        specialites.values().stream()
            .filter(specialite -> specialite.getCategorieId().equals(categorieId))
            .toList();
    return PaginationEnMemoire.extraire(new ArrayList<>(filtrees), page);
  }

  @Override
  public Optional<Specialite> trouverParId(Long id) {
    return Optional.ofNullable(specialites.get(id));
  }

  @Override
  public List<Specialite> trouverParCategories(List<Long> categorieIds) {
    return specialites.values().stream()
        .filter(specialite -> categorieIds.contains(specialite.getCategorieId()))
        .toList();
  }

  @Override
  public List<Specialite> trouverParIds(List<Long> ids) {
    return specialites.values().stream()
        .filter(specialite -> ids.contains(specialite.getId()))
        .toList();
  }

  @Override
  public Optional<Specialite> trouverParNom(String nom) {
    if (nom == null) {
      return Optional.empty();
    }
    return specialites.values().stream()
        .filter(specialite -> specialite.getNom().equalsIgnoreCase(nom.trim()))
        .findFirst();
  }

  @Override
  public Optional<Specialite> trouverParCategorieEtNom(Long categorieId, String nom) {
    if (nom == null) {
      return Optional.empty();
    }
    return specialites.values().stream()
        .filter(specialite -> specialite.getCategorieId().equals(categorieId))
        .filter(specialite -> specialite.getNom().equalsIgnoreCase(nom.trim()))
        .findFirst();
  }

  @Override
  public Specialite sauvegarder(Specialite specialite) {
    Long id = specialite.getId() == null ? prochainId++ : specialite.getId();
    Specialite enregistree =
        new Specialite(
            id,
            specialite.getCategorieId(),
            specialite.getNom(),
            specialite.getDescription(),
            specialite.estGenerale(),
            specialite.getCreeLe(),
            specialite.getModifieLe());
    specialites.put(id, enregistree);
    return enregistree;
  }

  public List<Specialite> toutes() {
    return List.copyOf(specialites.values());
  }
}
