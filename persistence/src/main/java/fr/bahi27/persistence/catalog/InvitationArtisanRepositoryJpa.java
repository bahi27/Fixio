package fr.bahi27.persistence.catalog;

import fr.bahi27.domain.catalog.InvitationArtisan;
import fr.bahi27.domain.catalog.InvitationArtisanRepository;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class InvitationArtisanRepositoryJpa implements InvitationArtisanRepository {

  private final InvitationArtisanSpringData springData;

  public InvitationArtisanRepositoryJpa(InvitationArtisanSpringData springData) {
    this.springData = springData;
  }

  @Override
  public InvitationArtisan sauvegarder(InvitationArtisan invitation) {
    return springData.save(new InvitationArtisanEntity(invitation)).versDomaine();
  }

  @Override
  public Optional<InvitationArtisan> trouverParEmpreinte(String empreinte) {
    return springData.findByEmpreinte(empreinte).map(InvitationArtisanEntity::versDomaine);
  }

  @Override
  @Transactional
  public void supprimerParSiret(String numeroSiret) {
    springData.supprimerParSiret(numeroSiret);
  }

  @Override
  @Transactional
  public void supprimerExpirees(Instant maintenant) {
    springData.supprimerExpirees(maintenant);
  }
}
