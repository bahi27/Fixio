package fr.bahi27.domain.request;

import java.util.List;
import java.util.Optional;

public interface PieceJointeRepository {

  Optional<PieceJointe> trouverParId(Long id);

  /** Au plus cinq pieces par demande : la liste est bornee par la regle metier. */
  List<PieceJointe> trouverParDemande(Long demandeId);

  PieceJointe sauvegarder(PieceJointe piece);

  void supprimer(Long id);

  /** Vrai si une piece jointe utilise ce fichier du stockage. */
  boolean existeCle(String cleStockage);
}
