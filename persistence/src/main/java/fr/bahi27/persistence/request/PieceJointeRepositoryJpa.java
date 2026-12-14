package fr.bahi27.persistence.request;

import fr.bahi27.domain.request.PieceJointe;
import fr.bahi27.domain.request.PieceJointeRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class PieceJointeRepositoryJpa implements PieceJointeRepository {

  private final PieceJointeSpringData springData;

  public PieceJointeRepositoryJpa(PieceJointeSpringData springData) {
    this.springData = springData;
  }

  @Override
  public Optional<PieceJointe> trouverParId(Long id) {
    return springData.findById(id).map(PieceJointeMapper::versDomaine);
  }

  @Override
  public List<PieceJointe> trouverParDemande(Long demandeId) {
    return springData.findByDemandeIdOrderByCreeLeAscIdAsc(demandeId).stream()
        .map(PieceJointeMapper::versDomaine)
        .toList();
  }

  @Override
  public PieceJointe sauvegarder(PieceJointe piece) {
    return PieceJointeMapper.versDomaine(springData.save(PieceJointeMapper.versEntite(piece)));
  }

  @Override
  public boolean existeCle(String cleStockage) {
    return springData.existsByCleStockage(cleStockage);
  }

  @Override
  public void supprimer(Long id) {
    springData.deleteById(id);
  }
}
