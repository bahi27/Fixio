package fr.bahi27.persistence.user;

import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class UtilisateurRepositoryJpa implements UtilisateurRepository {

  private final UtilisateurSpringData springData;

  public UtilisateurRepositoryJpa(UtilisateurSpringData springData) {
    this.springData = springData;
  }

  @Override
  public Optional<Utilisateur> trouverParId(Long id) {
    return springData.findById(id).map(UtilisateurMapper::versDomaine);
  }

  @Override
  public Optional<Utilisateur> trouverParEmail(String email) {
    return springData.findByEmail(email).map(UtilisateurMapper::versDomaine);
  }

  @Override
  public Utilisateur sauvegarder(Utilisateur utilisateur) {
    UtilisateurEntity enregistre = springData.save(UtilisateurMapper.versEntite(utilisateur));
    return UtilisateurMapper.versDomaine(enregistre);
  }
}
