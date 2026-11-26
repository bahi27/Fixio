package fr.bahi27.application.catalog;

import fr.bahi27.domain.catalog.CategorieMetier;
import fr.bahi27.domain.catalog.CategorieMetierRepository;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Repository en memoire : les tests de service n'ont pas besoin de base. */
public class FakeCategorieMetierRepository implements CategorieMetierRepository {

  private final Map<Long, CategorieMetier> categories = new LinkedHashMap<>();
  private long prochainId = 1;

  @Override
  public PageResultat<CategorieMetier> trouverTous(PageRequete page) {
    return PaginationEnMemoire.extraire(new ArrayList<>(categories.values()), page);
  }

  @Override
  public Optional<CategorieMetier> trouverParId(Long id) {
    return Optional.ofNullable(categories.get(id));
  }

  @Override
  public Optional<CategorieMetier> trouverParNom(String nom) {
    if (nom == null) {
      return Optional.empty();
    }
    return categories.values().stream()
        .filter(categorie -> categorie.getNom().equalsIgnoreCase(nom.trim()))
        .findFirst();
  }

  @Override
  public CategorieMetier sauvegarder(CategorieMetier categorie) {
    Long id = categorie.getId() == null ? prochainId++ : categorie.getId();
    CategorieMetier enregistree =
        new CategorieMetier(
            id,
            categorie.getNom(),
            categorie.getDescription(),
            categorie.getCreeLe(),
            categorie.getModifieLe());
    categories.put(id, enregistree);
    return enregistree;
  }

  public List<CategorieMetier> toutes() {
    return List.copyOf(categories.values());
  }
}
