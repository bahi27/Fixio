package fr.bahi27.domain.catalog;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.List;
import java.util.Optional;

public interface SpecialiteRepository {

  PageResultat<Specialite> trouverTous(PageRequete page);

  PageResultat<Specialite> trouverParCategorie(Long categorieId, PageRequete page);

  Optional<Specialite> trouverParId(Long id);

  /** Sert a enrichir une page de resultats sans une requete par specialite. */
  List<Specialite> trouverParIds(List<Long> ids);

  Optional<Specialite> trouverParNom(String nom);

  /** Tous les metiers de ces categories, generaux et precis. */
  List<Specialite> trouverParCategories(List<Long> categorieIds);

  Optional<Specialite> trouverParCategorieEtNom(Long categorieId, String nom);

  Specialite sauvegarder(Specialite specialite);
}
