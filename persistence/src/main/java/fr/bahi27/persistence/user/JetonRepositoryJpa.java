package fr.bahi27.persistence.user;

import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.JetonRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JetonRepositoryJpa implements JetonRepository {

  private final JetonSpringData springData;

  public JetonRepositoryJpa(JetonSpringData springData) {
    this.springData = springData;
  }

  @Override
  public Jeton sauvegarder(Jeton jeton) {
    JetonEntity enregistre = springData.save(JetonMapper.versEntite(jeton));
    return JetonMapper.versDomaine(enregistre);
  }

  @Override
  public Optional<Jeton> trouverParEmpreinte(String empreinte) {
    return springData.findByEmpreinte(empreinte).map(JetonMapper::versDomaine);
  }

  @Override
  @Transactional
  public void supprimerTousPourUtilisateur(Long utilisateurId) {
    springData.deleteByUtilisateurId(utilisateurId);
  }
}
