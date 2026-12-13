package fr.bahi27.application.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.FiltreAudit;
import fr.bahi27.domain.common.PageRequete;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class JournalAuditServiceTest {

  @Test
  void consulte_le_journal_avec_ou_sans_filtre() {
    FakeAudit audit = new FakeAudit();
    audit.enregistrer(
        EvenementAudit.nouveau(
            Acteur.systeme(), ActionAudit.DOCUMENT_PURGE, 1L, null, Instant.now()));
    audit.enregistrer(
        EvenementAudit.nouveau(
            new Acteur(2L, "203.0.113.1"), ActionAudit.ARTISAN_VERIFIE, 3L, null, Instant.now()));
    JournalAuditService service = new JournalAuditService(audit);
    PageRequete page = new PageRequete(0, 20);

    assertEquals(2, service.consulter(null, page).total());
    FiltreAudit verifications =
        new FiltreAudit(ActionAudit.ARTISAN_VERIFIE, null, null, null, null, null);
    assertEquals(3L, service.consulter(verifications, page).elements().getFirst().cibleId());
  }
}
