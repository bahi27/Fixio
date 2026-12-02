package fr.bahi27.persistence.request;

import fr.bahi27.domain.request.PieceJointe;

/** Conversion ecrite a la main entre l'entite JPA et l'objet du domaine. */
final class PieceJointeMapper {

  private PieceJointeMapper() {}

  static PieceJointe versDomaine(PieceJointeEntity entity) {
    return new PieceJointe(
        entity.getId(),
        entity.getDemandeId(),
        entity.getNomFichier(),
        entity.getCleStockage(),
        entity.getTypeMime(),
        entity.getTailleOctets(),
        entity.getCreeLe(),
        entity.getModifieLe());
  }

  static PieceJointeEntity versEntite(PieceJointe piece) {
    return new PieceJointeEntity(
        piece.getId(),
        piece.getDemandeId(),
        piece.getNomFichier(),
        piece.getCleStockage(),
        piece.getTypeMime(),
        piece.getTailleOctets(),
        piece.getCreeLe(),
        piece.getModifieLe());
  }
}
