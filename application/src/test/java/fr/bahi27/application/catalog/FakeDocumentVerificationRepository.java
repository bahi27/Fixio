package fr.bahi27.application.catalog;

import fr.bahi27.domain.catalog.DocumentVerification;
import fr.bahi27.domain.catalog.DocumentVerificationRepository;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Documents en memoire, dans l'ordre d'envoi. */
public class FakeDocumentVerificationRepository implements DocumentVerificationRepository {

  private final Map<Long, DocumentVerification> documents = new LinkedHashMap<>();
  private long prochainId = 1;

  @Override
  public Optional<DocumentVerification> trouverParId(Long id) {
    return Optional.ofNullable(documents.get(id));
  }

  @Override
  public List<DocumentVerification> trouverParProfil(Long profilArtisanId) {
    return documents.values().stream()
        .filter(document -> document.getProfilArtisanId().equals(profilArtisanId))
        .toList();
  }

  @Override
  public List<DocumentVerification> trouverASupprimer(Instant maintenant, int limite) {
    return documents.values().stream()
        .filter(d -> d.getSupprimerApres() != null && !d.getSupprimerApres().isAfter(maintenant))
        .sorted(Comparator.comparing(DocumentVerification::getSupprimerApres))
        .limit(limite)
        .toList();
  }

  @Override
  public DocumentVerification sauvegarder(DocumentVerification document) {
    Long id = document.getId() == null ? prochainId++ : document.getId();
    DocumentVerification enregistre =
        new DocumentVerification(
            id,
            document.getProfilArtisanId(),
            document.getNomFichier(),
            document.getCleStockage(),
            document.getTypeMime(),
            document.getTailleOctets(),
            document.estAssurance(),
            document.getEnvoyeLe(),
            document.getSupprimerApres());
    documents.put(id, enregistre);
    return enregistre;
  }

  @Override
  public boolean existeCle(String cleStockage) {
    return documents.values().stream().anyMatch(e -> e.getCleStockage().equals(cleStockage));
  }

  @Override
  public void supprimer(Long id) {
    documents.remove(id);
  }

  public int nombre() {
    return documents.size();
  }
}
