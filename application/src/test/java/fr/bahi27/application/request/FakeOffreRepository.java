package fr.bahi27.application.request;

import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.OffreRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Depot en memoire : rend des copies pour que seule la sauvegarde change l'etat enregistre. */
public class FakeOffreRepository implements OffreRepository {

  private final Map<Long, Offre> offres = new LinkedHashMap<>();
  private long prochainId = 1;

  @Override
  public Optional<Offre> trouverParId(Long id) {
    return Optional.ofNullable(offres.get(id)).map(FakeOffreRepository::copier);
  }

  @Override
  public List<Offre> trouverParDemande(Long demandeId) {
    List<Offre> trouvees = new ArrayList<>();
    for (Offre offre : offres.values()) {
      if (offre.getDemandeId().equals(demandeId)) {
        trouvees.add(copier(offre));
      }
    }
    return trouvees;
  }

  @Override
  public Offre sauvegarder(Offre offre) {
    Long id = offre.getId() == null ? prochainId++ : offre.getId();
    Offre enregistree = copier(offre, id);
    offres.put(id, enregistree);
    return copier(enregistree);
  }

  private static Offre copier(Offre offre) {
    return copier(offre, offre.getId());
  }

  private static Offre copier(Offre offre, Long id) {
    return new Offre(
        id,
        offre.getDemandeId(),
        offre.getArtisanId(),
        offre.getPrixProposeCentimes(),
        offre.getDescription(),
        offre.getDureeEstimeeHeures(),
        offre.getDateExpiration(),
        offre.getStatut(),
        offre.getCreeLe(),
        offre.getModifieLe());
  }
}
