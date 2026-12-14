package fr.bahi27.application.audit;

import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.FiltreAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Journal en memoire : garde les evenements dans l'ordre et filtre par action et cible. */
public class FakeAudit implements Audit {

  private final List<EvenementAudit> evenements = new ArrayList<>();

  @Override
  public void enregistrer(EvenementAudit evenement) {
    evenements.add(evenement);
  }

  @Override
  public PageResultat<EvenementAudit> rechercher(FiltreAudit filtre, PageRequete page) {
    List<EvenementAudit> retenus =
        evenements.stream()
            .filter(e -> filtre.action() == null || e.action() == filtre.action())
            .filter(e -> filtre.cibleId() == null || filtre.cibleId().equals(e.cibleId()))
            .toList()
            .reversed();
    int debut = Math.min(page.numero() * page.taille(), retenus.size());
    int fin = Math.min(debut + page.taille(), retenus.size());
    return new PageResultat<>(retenus.subList(debut, fin), retenus.size());
  }

  public List<EvenementAudit> evenements() {
    return List.copyOf(evenements);
  }

  @Override
  public int oublierAdressesIp(Instant limite) {
    return 0;
  }
}
