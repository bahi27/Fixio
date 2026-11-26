package fr.bahi27.persistence.catalog;

import fr.bahi27.domain.catalog.CategorieMetier;
import fr.bahi27.domain.catalog.CategorieMetierRepository;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
public class CategorieMetierRepositoryJpa implements CategorieMetierRepository {

  private static final Sort TRI_PAR_NOM = Sort.by(Sort.Order.asc("nom"), Sort.Order.asc("id"));

  private final CategorieMetierSpringData springData;

  public CategorieMetierRepositoryJpa(CategorieMetierSpringData springData) {
    this.springData = springData;
  }

  @Override
  public PageResultat<CategorieMetier> trouverTous(PageRequete page) {
    return PaginationJpa.versPageResultat(
        springData.findAll(PaginationJpa.versPageable(page, TRI_PAR_NOM)),
        CategorieMetierMapper::versDomaine);
  }

  @Override
  public Optional<CategorieMetier> trouverParId(Long id) {
    return springData.findById(id).map(CategorieMetierMapper::versDomaine);
  }

  @Override
  public Optional<CategorieMetier> trouverParNom(String nom) {
    return springData.findByNom(nom).map(CategorieMetierMapper::versDomaine);
  }

  @Override
  public CategorieMetier sauvegarder(CategorieMetier categorie) {
    CategorieMetierEntity enregistree =
        springData.save(CategorieMetierMapper.versEntite(categorie));
    return CategorieMetierMapper.versDomaine(enregistree);
  }
}
