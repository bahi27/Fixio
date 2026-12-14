package fr.bahi27.web.audit;

import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.CibleAudit;
import fr.bahi27.domain.common.EvenementAudit;
import java.time.Instant;

/** Ligne du journal vue par l'ADMIN : identifiants seulement, jamais d'email ni de nom. */
public record EvenementAuditReponse(
    Long id,
    Long acteurId,
    ActionAudit action,
    CibleAudit cible,
    Long cibleId,
    String detail,
    String adresseIp,
    Instant creeLe) {

  public static EvenementAuditReponse depuis(EvenementAudit evenement) {
    return new EvenementAuditReponse(
        evenement.id(),
        evenement.acteurId(),
        evenement.action(),
        evenement.cible(),
        evenement.cibleId(),
        evenement.detail(),
        evenement.adresseIp(),
        evenement.creeLe());
  }
}
