package fr.bahi27.application.request;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.DemandeRepository;
import fr.bahi27.domain.request.FiltreDemandes;
import fr.bahi27.domain.request.LieuDemande;
import fr.bahi27.domain.request.StatutDemande;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Depot en memoire : rend des copies pour que seule la sauvegarde change l'etat enregistre. */
public class FakeDemandeRepository implements DemandeRepository {

  private final Map<Long, Demande> demandes = new LinkedHashMap<>();
  private long prochainId = 1;

  @Override
  public Optional<Demande> trouverParId(Long id) {
    return Optional.ofNullable(demandes.get(id)).map(FakeDemandeRepository::copier);
  }

  @Override
  public PageResultat<Demande> trouverPubliees(
      List<Long> specialiteIds, Set<String> codesPostauxExclus, PageRequete page) {
    List<Demande> trouvees = new ArrayList<>();
    for (Demande demande : demandes.values()) {
      if (demande.peutRecevoirOffre()
          && specialiteIds.contains(demande.getSpecialiteId())
          && !codesPostauxExclus.contains(demande.getCodePostal())) {
        trouvees.add(demande);
      }
    }
    return paginer(trouvees, page);
  }

  @Override
  public PageResultat<Demande> trouverParClient(Long clientId, PageRequete page) {
    List<Demande> trouvees = new ArrayList<>();
    for (Demande demande : demandes.values()) {
      if (demande.appartientA(clientId)) {
        trouvees.add(demande);
      }
    }
    return paginer(trouvees, page);
  }

  @Override
  public long compterOuvertes(Long clientId) {
    return demandes.values().stream()
        .filter(demande -> demande.appartientA(clientId))
        .filter(
            demande ->
                demande.getStatut() == StatutDemande.BROUILLON
                    || demande.getStatut() == StatutDemande.PUBLIEE)
        .count();
  }

  @Override
  public PageResultat<Demande> rechercher(FiltreDemandes filtre, PageRequete page) {
    List<Demande> trouvees =
        demandes.values().stream()
            .filter(d -> filtre.statut() == null || d.getStatut() == filtre.statut())
            .filter(
                d ->
                    filtre.specialiteId() == null
                        || d.getSpecialiteId().equals(filtre.specialiteId()))
            .filter(d -> filtre.clientId() == null || d.getClientId().equals(filtre.clientId()))
            .filter(d -> filtre.masquee() == null || d.estMasquee() == filtre.masquee())
            .toList()
            .reversed();
    return paginer(trouvees, page);
  }

  @Override
  public List<Long> trouverIdsAExpirer(Instant maintenant, Instant inchangeeDepuis, int limite) {
    return demandes.values().stream()
        .filter(demande -> demande.estAExpirer(maintenant, inchangeeDepuis))
        .map(Demande::getId)
        .limit(limite)
        .toList();
  }

  @Override
  public Demande sauvegarder(Demande demande) {
    Long id = demande.getId() == null ? prochainId++ : demande.getId();
    Demande enregistree = copier(demande, id);
    demandes.put(id, enregistree);
    return copier(enregistree);
  }

  private static PageResultat<Demande> paginer(List<Demande> toutes, PageRequete page) {
    int debut = Math.min(page.numero() * page.taille(), toutes.size());
    int fin = Math.min(debut + page.taille(), toutes.size());
    List<Demande> elements = new ArrayList<>();
    for (Demande demande : toutes.subList(debut, fin)) {
      elements.add(copier(demande));
    }
    return new PageResultat<>(elements, toutes.size());
  }

  private static Demande copier(Demande demande) {
    return copier(demande, demande.getId());
  }

  private static Demande copier(Demande demande, Long id) {
    Demande copie = reconstituer(demande, id);
    copie.preciserMetier(demande.getPrecisionMetier());
    return copie;
  }

  private static Demande reconstituer(Demande demande, Long id) {
    return new Demande(
        id,
        demande.getClientId(),
        demande.getSpecialiteId(),
        new LieuDemande(demande.getAdresseId(), demande.getCodePostal(), demande.getVille()),
        demande.getTitre(),
        demande.getDescription(),
        demande.getBudgetMinCentimes(),
        demande.getBudgetMaxCentimes(),
        demande.getUrgence(),
        demande.getDateInterventionSouhaitee(),
        demande.getStatut(),
        demande.getCreeLe(),
        demande.getModifieLe(),
        demande.getMasqueeLe());
  }
}
