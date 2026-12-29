package fr.bahi27.persistence.catalog;

import fr.bahi27.domain.catalog.ArtisanSpecialite;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ProfilArtisanRepositoryJpa implements ProfilArtisanRepository {

  /** Les mieux notes d'abord, puis par anciennete pour une pagination stable. */
  private static final Sort TRI_RECHERCHE =
      Sort.by(Sort.Order.desc("noteMoyenne"), Sort.Order.asc("id"));

  private final ProfilArtisanSpringData springData;
  private final ArtisanSpecialiteSpringData specialitesSpringData;

  public ProfilArtisanRepositoryJpa(
      ProfilArtisanSpringData springData, ArtisanSpecialiteSpringData specialitesSpringData) {
    this.springData = springData;
    this.specialitesSpringData = specialitesSpringData;
  }

  @Override
  public Optional<ProfilArtisan> trouverParId(Long id) {
    return springData.findById(id).map(this::versDomaineAvecSpecialites);
  }

  @Override
  public Optional<ProfilArtisan> trouverParUtilisateur(Long utilisateurId) {
    return springData.findByUtilisateurId(utilisateurId).map(this::versDomaineAvecSpecialites);
  }

  @Override
  public Optional<ProfilArtisan> trouverParSiret(String numeroSiret) {
    return springData.findByNumeroSiret(numeroSiret).map(this::versDomaineAvecSpecialites);
  }

  @Override
  public PageResultat<ProfilArtisan> rechercher(Long specialiteId, String ville, PageRequete page) {
    Page<ProfilArtisanEntity> resultat =
        springData.rechercherVerifies(
            specialiteId, ville, PaginationJpa.versPageable(page, TRI_RECHERCHE));
    return new PageResultat<>(versDomaine(resultat.getContent()), resultat.getTotalElements());
  }

  @Override
  public PageResultat<ProfilArtisan> trouverParStatut(StatutVerification statut, PageRequete page) {
    Page<ProfilArtisanEntity> resultat =
        springData.findByStatutVerification(
            statut.name(), PaginationJpa.versPageable(page, Sort.by("creeLe", "id")));
    return new PageResultat<>(versDomaine(resultat.getContent()), resultat.getTotalElements());
  }

  @Override
  public List<ProfilArtisan> trouverDisponibles(String villeNormalisee) {
    return versDomaine(
        springData.findByStatutVerificationAndVilleNormaliseeAndDisponibleTrue(
            StatutVerification.VERIFIE.name(), villeNormalisee));
  }

  @Override
  public List<ProfilArtisan> trouverParIds(List<Long> ids) {
    return versDomaine(springData.findAllById(ids));
  }

  /** Une seule lecture des specialites pour tous les profils. */
  private List<ProfilArtisan> versDomaine(List<ProfilArtisanEntity> entites) {
    Map<Long, List<ArtisanSpecialiteEntity>> liens = liensDesProfils(entites);
    return entites.stream()
        .map(
            entite ->
                ProfilArtisanMapper.versDomaine(
                    entite, liens.getOrDefault(entite.getId(), List.of())))
        .toList();
  }

  @Override
  @Transactional
  public ProfilArtisan sauvegarder(ProfilArtisan profil) {
    ProfilArtisanEntity enregistre = springData.save(ProfilArtisanMapper.versEntite(profil));
    List<ArtisanSpecialiteEntity> specialites =
        synchroniserSpecialites(enregistre.getId(), profil.getSpecialites());
    return ProfilArtisanMapper.versDomaine(enregistre, specialites);
  }

  private ProfilArtisan versDomaineAvecSpecialites(ProfilArtisanEntity entite) {
    return ProfilArtisanMapper.versDomaine(
        entite, specialitesSpringData.findByProfilArtisanId(entite.getId()));
  }

  private Map<Long, List<ArtisanSpecialiteEntity>> liensDesProfils(
      List<ProfilArtisanEntity> profils) {
    List<Long> ids = profils.stream().map(ProfilArtisanEntity::getId).toList();
    if (ids.isEmpty()) {
      return Map.of();
    }
    return specialitesSpringData.findByProfilArtisanIdIn(ids).stream()
        .collect(Collectors.groupingBy(ArtisanSpecialiteEntity::getProfilArtisanId));
  }

  private List<ArtisanSpecialiteEntity> synchroniserSpecialites(
      Long profilId, List<ArtisanSpecialite> specialites) {
    List<ArtisanSpecialiteEntity> existantes =
        specialitesSpringData.findByProfilArtisanId(profilId);
    List<ArtisanSpecialiteEntity> aSupprimer =
        existantes.stream()
            .filter(
                entite ->
                    specialites.stream()
                        .noneMatch(specialite -> entite.getId().equals(specialite.getId())))
            .toList();
    specialitesSpringData.deleteAll(aSupprimer);
    return specialitesSpringData.saveAll(
        specialites.stream()
            .map(specialite -> ArtisanSpecialiteMapper.versEntite(specialite, profilId))
            .toList());
  }
}
