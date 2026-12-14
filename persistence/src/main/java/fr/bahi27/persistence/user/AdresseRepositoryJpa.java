package fr.bahi27.persistence.user;

import fr.bahi27.domain.user.Adresse;
import fr.bahi27.domain.user.AdresseRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class AdresseRepositoryJpa implements AdresseRepository {

  private final AdresseSpringData springData;

  public AdresseRepositoryJpa(AdresseSpringData springData) {
    this.springData = springData;
  }

  @Override
  public List<Adresse> trouverToutesParUtilisateur(Long utilisateurId) {
    return springData.findByUtilisateurId(utilisateurId).stream()
        .map(AdresseMapper::versDomaine)
        .toList();
  }

  @Override
  public List<Adresse> trouverParUtilisateur(Long utilisateurId) {
    return springData.findByUtilisateurIdAndSupprimeeLeIsNull(utilisateurId).stream()
        .map(AdresseMapper::versDomaine)
        .toList();
  }

  @Override
  public Optional<Adresse> trouverParId(Long id) {
    return springData.findById(id).map(AdresseMapper::versDomaine);
  }

  @Override
  public Adresse sauvegarder(Adresse adresse) {
    AdresseEntity enregistree = springData.save(AdresseMapper.versEntite(adresse));
    return AdresseMapper.versDomaine(enregistree);
  }
}
