package fr.bahi27.web.request;

import fr.bahi27.domain.request.PieceJointe;
import java.time.Instant;

/** Description d'une piece jointe ; la cle de stockage n'est jamais exposee. */
public record PieceJointeReponse(
    Long id, String nomFichier, String typeMime, Long tailleOctets, Instant creeLe) {

  public static PieceJointeReponse depuis(PieceJointe piece) {
    return new PieceJointeReponse(
        piece.getId(),
        piece.getNomFichier(),
        piece.getTypeMime(),
        piece.getTailleOctets(),
        piece.getCreeLe());
  }
}
