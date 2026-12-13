package fr.bahi27.application.audit;

import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.FiltreAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;

/** ADMIN : consultation du journal d'audit, en lecture seule. */
public class JournalAuditService {

  private final Audit audit;

  public JournalAuditService(Audit audit) {
    this.audit = audit;
  }

  public PageResultat<EvenementAudit> consulter(FiltreAudit filtre, PageRequete page) {
    return audit.rechercher(filtre == null ? FiltreAudit.aucun() : filtre, page);
  }
}
