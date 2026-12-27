package fr.bahi27.persistence.catalog;

import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.catalog.SpecialiteRepository;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
public class SpecialiteRepositoryJpa implements SpecialiteRepository {

  private static final Sort TRI_PAR_NOM = Sort.by(Sort.Order.asc("nom"), Sort.Order.asc("id"));

  private final SpecialiteSpringData springData;

  public SpecialiteRepositoryJpa(SpecialiteSpringData springData) {
    this.springData = springData;
  }

  @Override
  public PageResultat<Specialite> trouverTous(PageRequete page) {
    return PaginationJpa.versPageResultat(
        springData.findAll(PaginationJpa.versPageable(page, TRI_PAR_NOM)),
        SpecialiteMapper::versDomaine);
  }

  @Override
  public PageResultat<Specialite> trouverParCategorie(Long categorieId, PageRequete page) {
    return PaginationJpa.versPageResultat(
        springData.findByCategorieId(categorieId, PaginationJpa.versPageable(page, TRI_PAR_NOM)),
        SpecialiteMapper::versDomaine);
  }

  @Override
  public Optional<Specialite> trouverParId(Long id) {
    return springData.findById(id).map(SpecialiteMapper::versDomaine);
  }

  @Override
  public List<Specialite> trouverParCategories(List<Long> categorieIds) {
    if (categorieIds.isEmpty()) {
      return List.of();
    }
    return springData.findByCategorieIdIn(categorieIds).stream()
        .map(SpecialiteMapper::versDomaine)
        .toList();
  }

  @Override
  public List<Specialite> trouverParIds(List<Long> ids) {
    if (ids.isEmpty()) {
      return List.of();
    }
    return springData.findAllById(ids).stream().map(SpecialiteMapper::versDomaine).toList();
  }

  @Override
  public Optional<Specialite> trouverParNom(String nom) {
    return springData.findByNom(nom).map(SpecialiteMapper::versDomaine);
  }

  @Override
  public Optional<Specialite> trouverParCategorieEtNom(Long categorieId, String nom) {
    return springData.findByCategorieIdAndNom(categorieId, nom).map(SpecialiteMapper::versDomaine);
  }

  @Override
  public Specialite sauvegarder(Specialite specialite) {
    SpecialiteEntity enregistree = springData.save(SpecialiteMapper.versEntite(specialite));
    return SpecialiteMapper.versDomaine(enregistree);
  }
}
