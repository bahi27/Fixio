package fr.bahi27.application.payment;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.payment.PaiementEnTrop;
import fr.bahi27.domain.payment.PaiementEnTropRepository;
import fr.bahi27.domain.payment.PaiementRecu;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Paiements en trop en memoire : chaque lecture rend une copie, comme une base. */
public class FakePaiementEnTropRepository implements PaiementEnTropRepository {

  private final Map<Long, PaiementEnTrop> lignes = new LinkedHashMap<>();
  private long suivant = 1;

  @Override
  public PaiementEnTrop sauvegarder(PaiementEnTrop enTrop) {
    Long id = enTrop.getId() == null ? suivant++ : enTrop.getId();
    lignes.put(id, copie(enTrop, id));
    return copie(enTrop, id);
  }

  private static PaiementEnTrop copie(PaiementEnTrop e, Long id) {
    return new PaiementEnTrop(
        id,
        e.getPaiementId(),
        new PaiementRecu(
            e.getPaiementId(), null, e.getPaiementExterne(), e.getMontantCentimes(), e.getDevise()),
        e.getMotif(),
        new PaiementEnTrop.Suivi(
            e.getStatut(), e.getTentatives(), e.getCreeLe(), e.getRembourseLe()));
  }

  @Override
  public Optional<PaiementEnTrop> trouverParId(Long id) {
    return Optional.ofNullable(lignes.get(id)).map(e -> copie(e, id));
  }

  @Override
  public Optional<PaiementEnTrop> trouverParPaiementExterne(String paiementExterne) {
    return lignes.values().stream()
        .filter(e -> e.getPaiementExterne().equals(paiementExterne))
        .findFirst()
        .map(e -> copie(e, e.getId()));
  }

  @Override
  public PageResultat<PaiementEnTrop> trouver(PageRequete page) {
    List<PaiementEnTrop> tous = lignes.values().stream().map(e -> copie(e, e.getId())).toList();
    return new PageResultat<>(tous.reversed(), tous.size());
  }
}
