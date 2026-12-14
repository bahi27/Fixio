package fr.bahi27.application.request;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.request.FiltreOffres;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.OffreRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Depot en memoire : rend des copies, et applique l'unicite demande + artisan comme la base. */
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
  public Optional<Offre> trouverParDemandeEtArtisan(Long demandeId, Long artisanId) {
    for (Offre offre : trouverParDemande(demandeId)) {
      if (offre.getArtisanId().equals(artisanId)) {
        return Optional.of(offre);
      }
    }
    return Optional.empty();
  }

  @Override
  public PageResultat<Offre> trouverParDemande(Long demandeId, PageRequete page) {
    List<Offre> trouvees = new ArrayList<>(trouverParDemande(demandeId));
    return paginer(trouvees.reversed(), page);
  }

  /** Les plus recentes d'abord : ordre inverse d'insertion. */
  @Override
  public PageResultat<Offre> trouverParArtisan(Long artisanId, PageRequete page) {
    List<Offre> trouvees = new ArrayList<>();
    for (Offre offre : offres.values()) {
      if (offre.getArtisanId().equals(artisanId)) {
        trouvees.addFirst(copier(offre));
      }
    }
    return paginer(trouvees, page);
  }

  @Override
  public List<Offre> trouverEnAttenteExpirees(Instant maintenant, int limite) {
    List<Offre> trouvees = new ArrayList<>();
    for (Offre offre : offres.values()) {
      if (trouvees.size() < limite && offre.estEnAttente() && offre.estExpiree(maintenant)) {
        trouvees.add(copier(offre));
      }
    }
    return trouvees;
  }

  @Override
  public long compterEnAttente(Long artisanId) {
    return offres.values().stream()
        .filter(offre -> offre.getArtisanId().equals(artisanId) && offre.estEnAttente())
        .count();
  }

  @Override
  public Offre sauvegarder(Offre offre) {
    if (offre.getId() == null
        && trouverParDemandeEtArtisan(offre.getDemandeId(), offre.getArtisanId()).isPresent()) {
      throw new RegleMetierException("Vous avez deja fait une offre sur cette demande");
    }
    Long id = offre.getId() == null ? prochainId++ : offre.getId();
    Offre enregistree = copier(offre, id);
    offres.put(id, enregistree);
    return copier(enregistree);
  }

  @Override
  public PageResultat<Offre> rechercher(FiltreOffres filtre, PageRequete page) {
    List<Offre> trouvees =
        offres.values().stream()
            .filter(o -> filtre.statut() == null || o.getStatut() == filtre.statut())
            .filter(o -> filtre.demandeId() == null || o.getDemandeId().equals(filtre.demandeId()))
            .filter(o -> filtre.artisanId() == null || o.getArtisanId().equals(filtre.artisanId()))
            .toList()
            .reversed();
    return paginer(trouvees, page);
  }

  static PageResultat<Offre> paginer(List<Offre> toutes, PageRequete page) {
    int debut = Math.min(page.numero() * page.taille(), toutes.size());
    int fin = Math.min(debut + page.taille(), toutes.size());
    return new PageResultat<>(toutes.subList(debut, fin), toutes.size());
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
