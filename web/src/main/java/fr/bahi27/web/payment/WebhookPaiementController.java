package fr.bahi27.web.payment;

import fr.bahi27.application.payment.ReceptionEvenementsPaiement;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Seule route publique du paiement : le corps brut est lu tel quel, car la signature porte sur les
 * octets exacts. Un evenement deja recu repond aussi 204, pour que le prestataire cesse de
 * l'envoyer.
 */
@RestController
public class WebhookPaiementController {

  private final ReceptionEvenementsPaiement reception;

  public WebhookPaiementController(ReceptionEvenementsPaiement reception) {
    this.reception = reception;
  }

  @PostMapping("/api/paiements/webhook")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void recevoir(
      @RequestBody(required = false) String corps,
      @RequestHeader(value = "Stripe-Signature", required = false) String signature) {
    reception.recevoir(corps, signature);
  }
}
