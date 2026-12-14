package fr.bahi27.domain.catalog;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface DocumentVerificationRepository {

  Optional<DocumentVerification> trouverParId(Long id);

  /** Trois documents en cours au plus par profil : la liste n'est pas paginee. */
  List<DocumentVerification> trouverParProfil(Long profilArtisanId);

  /** Documents dont la date de suppression est passee, les plus anciens d'abord. */
  List<DocumentVerification> trouverASupprimer(Instant maintenant, int limite);

  DocumentVerification sauvegarder(DocumentVerification document);

  void supprimer(Long id);

  /** Vrai si un document de verification utilise ce fichier du stockage. */
  boolean existeCle(String cleStockage);
}
