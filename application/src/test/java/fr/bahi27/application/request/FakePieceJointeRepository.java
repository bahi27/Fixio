package fr.bahi27.application.request;

import fr.bahi27.domain.request.PieceJointe;
import fr.bahi27.domain.request.PieceJointeRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class FakePieceJointeRepository implements PieceJointeRepository {

  private final Map<Long, PieceJointe> pieces = new LinkedHashMap<>();
  private long prochainId = 1;

  @Override
  public Optional<PieceJointe> trouverParId(Long id) {
    return Optional.ofNullable(pieces.get(id));
  }

  @Override
  public List<PieceJointe> trouverParDemande(Long demandeId) {
    List<PieceJointe> trouvees = new ArrayList<>();
    for (PieceJointe piece : pieces.values()) {
      if (piece.getDemandeId().equals(demandeId)) {
        trouvees.add(piece);
      }
    }
    return trouvees;
  }

  @Override
  public PieceJointe sauvegarder(PieceJointe piece) {
    Long id = piece.getId() == null ? prochainId++ : piece.getId();
    PieceJointe enregistree =
        new PieceJointe(
            id,
            piece.getDemandeId(),
            piece.getNomFichier(),
            piece.getCleStockage(),
            piece.getTypeMime(),
            piece.getTailleOctets(),
            piece.getCreeLe(),
            piece.getModifieLe());
    pieces.put(id, enregistree);
    return enregistree;
  }

  @Override
  public boolean existeCle(String cleStockage) {
    return pieces.values().stream().anyMatch(e -> e.getCleStockage().equals(cleStockage));
  }

  @Override
  public void supprimer(Long id) {
    pieces.remove(id);
  }
}
