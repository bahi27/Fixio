package fr.bahi27.web.audit;

import fr.bahi27.application.audit.JournalAuditService;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.CibleAudit;
import fr.bahi27.domain.common.FiltreAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import java.time.Instant;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Journal d'audit : role ADMIN exige par la chaine de securite, lecture seule. */
@RestController
@RequestMapping("/api/admin/audit")
public class AdminAuditController {

  private final JournalAuditService journalAuditService;

  public AdminAuditController(JournalAuditService journalAuditService) {
    this.journalAuditService = journalAuditService;
  }

  /** Dates au format ISO-8601 (ex : 2026-12-01T00:00:00Z) ; chaque filtre est facultatif. */
  @GetMapping
  public PageReponse<EvenementAuditReponse> consulter(
      @RequestParam(required = false) ActionAudit action,
      @RequestParam(required = false) Long acteurId,
      @RequestParam(required = false) CibleAudit cible,
      @RequestParam(required = false) Long cibleId,
      @RequestParam(required = false) Instant depuis,
      @RequestParam(required = false) Instant jusqua,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    FiltreAudit filtre = new FiltreAudit(action, acteurId, cible, cibleId, depuis, jusqua);
    return PageReponse.depuis(
        journalAuditService.consulter(filtre, pageRequete),
        pageRequete,
        EvenementAuditReponse::depuis);
  }
}
