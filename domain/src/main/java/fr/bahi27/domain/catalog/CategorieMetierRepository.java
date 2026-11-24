package fr.bahi27.domain.catalog;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.Optional;

public interface CategorieMetierRepository {

  PageResultat<CategorieMetier> trouverTous(PageRequete page);

  Optional<CategorieMetier> trouverParId(Long id);

  Optional<CategorieMetier> trouverParNom(String nom);

  CategorieMetier sauvegarder(CategorieMetier categorie);
}
