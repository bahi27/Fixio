package fr.bahi27.domain.request;

import java.util.List;

public interface PieceJointeRepository {

  List<PieceJointe> trouverParDemande(Long demandeId);

  PieceJointe sauvegarder(PieceJointe piece);
}
