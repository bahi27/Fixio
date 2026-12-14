package fr.bahi27.web.payment;

import fr.bahi27.application.payment.SequestreService;
import fr.bahi27.domain.payment.SessionPaiement;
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

  public PaiementClientController(SequestreService service) {
    this.service = service;
  }

  @GetMapping
  public PaiementDeLaMissionReponse consulter(
      HttpServletRequest requete, @PathVariable Long missionId) {
    return new PaiementDeLaMissionReponse(
        service.estActif(),
        service
            .consulterPourClient(clientId(requete), missionId)
            .map(PaiementReponse::depuis)
            .orElse(null));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public SessionPaiementReponse payer(HttpServletRequest requete, @PathVariable Long missionId) {
    SessionPaiement session = service.payer(clientId(requete), missionId);
    return new SessionPaiementReponse(session.url(), session.payee());
  }

  @PostMapping("/fin")
  public PaiementReponse confirmerFin(HttpServletRequest requete, @PathVariable Long missionId) {
    return PaiementReponse.depuis(service.confirmerFin(clientId(requete), missionId));
  }

  private static Long clientId(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
