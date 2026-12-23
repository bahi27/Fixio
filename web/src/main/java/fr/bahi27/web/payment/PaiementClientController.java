package fr.bahi27.web.payment;

import fr.bahi27.application.payment.SequestreService;
import fr.bahi27.application.payment.SessionsPaiement;
import fr.bahi27.domain.payment.SessionPaiement;
import fr.bahi27.web.common.ActeurCourant;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clients/moi/missions/{missionId}/paiement")
public class PaiementClientController {

  private final SequestreService service;
  private final SessionsPaiement sessions;

  public PaiementClientController(SequestreService service, SessionsPaiement sessions) {
    this.service = service;
    this.sessions = sessions;
  }

  @GetMapping
  public PaiementDeLaMissionReponse consulter(
      HttpServletRequest requete, @PathVariable Long missionId) {
    return PaiementDeLaMissionReponse.depuis(
        service.estActif(), service.consulterPourClient(clientId(requete), missionId));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public SessionPaiementReponse payer(HttpServletRequest requete, @PathVariable Long missionId) {
    SessionPaiement session = sessions.payer(clientId(requete), missionId);
    return new SessionPaiementReponse(session.url(), session.payee());
  }

  /**
   * Retour de la page du prestataire : le serveur relit la session chez lui et confirme sans
   * attendre le webhook. Le navigateur ne fait que demander ; il ne decide jamais du paiement.
   */
  @PostMapping("/verification")
  public PaiementDeLaMissionReponse verifier(
      HttpServletRequest requete, @PathVariable Long missionId) {
    Long clientId = clientId(requete);
    sessions.verifierRetour(clientId, missionId);
    return PaiementDeLaMissionReponse.depuis(
        service.estActif(), service.consulterPourClient(clientId, missionId));
  }

  @PostMapping("/fin")
  public PaiementReponse confirmerFin(HttpServletRequest requete, @PathVariable Long missionId) {
    return PaiementReponse.depuis(service.confirmerFin(ActeurCourant.depuis(requete), missionId));
  }

  private static Long clientId(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
