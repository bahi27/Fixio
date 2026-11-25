package fr.bahi27.domain.catalog;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.Optional;

public interface SpecialiteRepository {

  PageResultat<Specialite> trouverTous(PageRequete page);

  PageResultat<Specialite> trouverParCategorie(Long categorieId, PageRequete page);

  Optional<Specialite> trouverParId(Long id);

  Optional<Specialite> trouverParNom(String nom);

  Optional<Specialite> trouverParCategorieEtNom(Long categorieId, String nom);

  Specialite sauvegarder(Specialite specialite);
}
