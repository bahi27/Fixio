package fr.bahi27.domain.request;

import java.util.List;
import java.util.Optional;

public interface OffreRepository {

  Optional<Offre> trouverParId(Long id);

  List<Offre> trouverParDemande(Long demandeId);

  Offre sauvegarder(Offre offre);
}
