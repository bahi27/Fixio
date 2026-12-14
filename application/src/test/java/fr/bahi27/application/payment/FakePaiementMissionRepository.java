package fr.bahi27.application.payment;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.FiltrePaiements;
import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.PaiementMissionRepository;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

public class FakePaiementMissionRepository implements PaiementMissionRepository {

  private final Map<Long, PaiementMission> paiements = new LinkedHashMap<>();
  private long suivant = 1;

  @Override
  public PaiementMission sauvegarder(PaiementMission paiement) {
    Long id = paiement.getId();
    if (id == null) {
      if (trouverParMission(paiement.getMissionId()).isPresent()) {
        throw new RegleMetierException("Un paiement existe deja pour cette mission");
      }
      id = suivant++;
    }
    PaiementMission copie =
        new PaiementMission(
            new PaiementMission.Reference(
                id,
                paiement.getMissionId(),
                paiement.getClientId(),
                paiement.getProfilArtisanId(),
                paiement.getMontantCentimes()),
            paiement.getStatut(),
            new PaiementMission.Externe(
                paiement.getSessionExterne(), paiement.getPaiementExterne()),
            new PaiementMission.Dates(
                paiement.getCreeLe(),
                paiement.getPayeLe(),
                paiement.getLitigeLe(),
                paiement.getClotureLe()));
    paiements.put(id, copie);
    return copie;
  }

  @Override
  public Optional<PaiementMission> trouverParId(Long id) {
    return Optional.ofNullable(paiements.get(id));
  }

  @Override
  public Optional<PaiementMission> trouverParMission(Long missionId) {
    return premier(p -> p.getMissionId().equals(missionId));
  }

  @Override
  public Optional<PaiementMission> trouverParPaiementExterne(String paiementExterne) {
    return premier(p -> Objects.equals(p.getPaiementExterne(), paiementExterne));
  }

  @Override
  public PageResultat<PaiementMission> trouverParArtisan(Long profilArtisanId, PageRequete page) {
    return page(p -> p.getProfilArtisanId().equals(profilArtisanId));
  }

  @Override
  public PageResultat<PaiementMission> trouver(FiltrePaiements filtre, PageRequete page) {
    return page(
        p ->
            (filtre.statut() == null || p.getStatut() == filtre.statut())
                && (filtre.litige() == null || p.estEnLitige() == filtre.litige()));
  }

  private Optional<PaiementMission> premier(Predicate<PaiementMission> critere) {
    return paiements.values().stream().filter(critere).findFirst();
  }

  private PageResultat<PaiementMission> page(Predicate<PaiementMission> critere) {
    List<PaiementMission> retenus =
        paiements.values().stream()
            .filter(critere)
            .sorted(Comparator.comparing(PaiementMission::getId).reversed())
            .toList();
    return new PageResultat<>(retenus, retenus.size());
  }
}
