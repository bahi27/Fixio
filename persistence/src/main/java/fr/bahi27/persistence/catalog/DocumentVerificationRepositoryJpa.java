package fr.bahi27.persistence.catalog;

import fr.bahi27.domain.catalog.DocumentVerification;
import fr.bahi27.domain.catalog.DocumentVerificationRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class DocumentVerificationRepositoryJpa implements DocumentVerificationRepository {

  private final DocumentVerificationSpringData springData;

  public DocumentVerificationRepositoryJpa(DocumentVerificationSpringData springData) {
    this.springData = springData;
  }

  @Override
  public Optional<DocumentVerification> trouverParId(Long id) {
    return springData.findById(id).map(DocumentVerificationEntity::versDomaine);
  }

  @Override
  public List<DocumentVerification> trouverParProfil(Long profilArtisanId) {
    return springData.findByProfilArtisanIdOrderByEnvoyeLeAscIdAsc(profilArtisanId).stream()
        .map(DocumentVerificationEntity::versDomaine)
        .toList();
  }

  @Override
  public List<DocumentVerification> trouverASupprimer(Instant maintenant, int limite) {
    return springData.trouverASupprimer(maintenant, PageRequest.of(0, limite)).stream()
        .map(DocumentVerificationEntity::versDomaine)
        .toList();
  }

  @Override
  @Transactional
  public DocumentVerification sauvegarder(DocumentVerification document) {
    return springData.saveAndFlush(DocumentVerificationEntity.depuis(document)).versDomaine();
  }

  @Override
  public boolean existeCle(String cleStockage) {
    return springData.existsByCleStockage(cleStockage);
  }

  @Override
  @Transactional
  public void supprimer(Long id) {
    springData.deleteById(id);
  }
}
