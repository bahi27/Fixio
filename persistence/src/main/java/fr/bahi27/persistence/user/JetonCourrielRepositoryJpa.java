package fr.bahi27.persistence.user;

import fr.bahi27.domain.user.JetonCourriel;
import fr.bahi27.domain.user.JetonCourrielRepository;
import fr.bahi27.domain.user.UsageJeton;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JetonCourrielRepositoryJpa implements JetonCourrielRepository {

  private final JetonCourrielSpringData springData;

  public JetonCourrielRepositoryJpa(JetonCourrielSpringData springData) {
    this.springData = springData;
  }

  @Override
  public JetonCourriel sauvegarder(JetonCourriel jeton) {
    JetonCourrielEntity enregistre = springData.save(versEntite(jeton));
    return versDomaine(enregistre);
  }

  @Override
  public Optional<JetonCourriel> trouverParEmpreinte(String empreinte) {
    return springData.findByEmpreinte(empreinte).map(JetonCourrielRepositoryJpa::versDomaine);
  }

  @Override
  @Transactional
  public void invaliderOuverts(Long utilisateurId, UsageJeton usage, Instant maintenant) {
    springData.invaliderOuverts(utilisateurId, usage, maintenant);
  }

  @Override
  @Transactional
  public void supprimerPourUtilisateur(Long utilisateurId) {
    springData.deleteByUtilisateurId(utilisateurId);
  }

  private static JetonCourriel versDomaine(JetonCourrielEntity e) {
    return new JetonCourriel(
        e.getId(),
        e.getUtilisateurId(),
        e.getUsage(),
        e.getEmpreinte(),
        e.getCreeLe(),
        e.getExpireLe(),
        e.getUtiliseLe(),
        e.getEmailCible());
  }

  private static JetonCourrielEntity versEntite(JetonCourriel j) {
    return new JetonCourrielEntity(
        j.getId(),
        j.getUtilisateurId(),
        j.getUsage(),
        j.getEmpreinte(),
        j.getCreeLe(),
        j.getExpireLe(),
        j.getUtiliseLe(),
        j.getEmailCible());
  }
}
