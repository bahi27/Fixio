package fr.bahi27.application.payment;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.CompteVersement;
import fr.bahi27.domain.payment.CompteVersementRepository;
import fr.bahi27.domain.payment.StatutTransfert;
import fr.bahi27.domain.payment.TransfertArtisan;
import fr.bahi27.domain.payment.TransfertArtisanRepository;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/** Transferts en memoire : chaque lecture rend une copie, comme une base. */
public class FakeTransfertArtisanRepository implements TransfertArtisanRepository {

  private final Map<Long, TransfertArtisan> transferts = new LinkedHashMap<>();
  private final CompteVersementRepository comptes;
  private long suivant = 1;

  public FakeTransfertArtisanRepository(CompteVersementRepository comptes) {
    this.comptes = comptes;
  }

  @Override
  public TransfertArtisan sauvegarder(TransfertArtisan transfert) {
    Long id = transfert.getId();
    if (id == null) {
      if (trouverParPaiement(transfert.getPaiementId()).isPresent()) {
        throw new RegleMetierException("Un versement existe deja pour cette mission");
      }
      id = suivant++;
    }
    transferts.put(id, copie(transfert, id));
    return copie(transfert, id);
  }

  private static TransfertArtisan copie(TransfertArtisan t, Long id) {
    return new TransfertArtisan(
        new TransfertArtisan.Reference(
            id, t.getPaiementId(), t.getMissionId(), t.getProfilArtisanId()),
        new TransfertArtisan.Montants(t.getMontantBrutCentimes(), t.getCommissionCentimes()),
        new TransfertArtisan.Suivi(
            t.getStatut(), t.getTransfertExterne(), t.getTentatives(), t.getDerniereErreur()),
        new TransfertArtisan.Dates(t.getCreeLe(), t.getTenteLe(), t.getClotureLe()));
  }

  @Override
  public Optional<TransfertArtisan> trouverParId(Long id) {
    return premier(t -> t.getId().equals(id));
  }

  @Override
  public Optional<TransfertArtisan> trouverParPaiement(Long paiementId) {
    return premier(t -> t.getPaiementId().equals(paiementId));
  }

  @Override
  public Optional<TransfertArtisan> trouverParTransfertExterne(String transfertExterne) {
    return premier(t -> Objects.equals(t.getTransfertExterne(), transfertExterne));
  }

  @Override
  public PageResultat<TransfertArtisan> trouverParArtisan(Long profilArtisanId, PageRequete page) {
    return page(t -> t.getProfilArtisanId().equals(profilArtisanId));
  }

  @Override
  public PageResultat<TransfertArtisan> trouver(StatutTransfert statut, PageRequete page) {
    return page(t -> statut == null || t.getStatut() == statut);
  }

  @Override
  public List<Long> trouverIdsAReprendre(int tentativesMax, Instant enCoursAvant, int limite) {
    return transferts.values().stream()
        .filter(t -> aReprendre(t, tentativesMax, enCoursAvant))
        .map(TransfertArtisan::getId)
        .limit(limite)
        .toList();
  }

  private boolean aReprendre(TransfertArtisan t, int tentativesMax, Instant enCoursAvant) {
    return switch (t.getStatut()) {
      case A_RELANCER -> t.getTentatives() < tentativesMax;
      case EN_COURS -> t.getTenteLe().isBefore(enCoursAvant);
      case EN_ATTENTE_COMPTE ->
          comptes
              .trouverParProfilArtisan(t.getProfilArtisanId())
              .filter(CompteVersement::estActif)
              .isPresent();
      default -> false;
    };
  }

  private Optional<TransfertArtisan> premier(Predicate<TransfertArtisan> critere) {
    return transferts.values().stream().filter(critere).findFirst().map(t -> copie(t, t.getId()));
  }

  private PageResultat<TransfertArtisan> page(Predicate<TransfertArtisan> critere) {
    List<TransfertArtisan> retenus =
        transferts.values().stream().filter(critere).toList().reversed();
    return new PageResultat<>(retenus, retenus.size());
  }
}
