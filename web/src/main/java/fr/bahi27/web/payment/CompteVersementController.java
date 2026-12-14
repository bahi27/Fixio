package fr.bahi27.web.payment;

import fr.bahi27.application.payment.CompteVersementService;
import fr.bahi27.web.common.ActeurCourant;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Compte de versement de l'artisan connecte : etat, inscription chez le prestataire, retour. */
@RestController
@RequestMapping("/api/artisans/moi/compte-versement")
public class CompteVersementController {

  private final CompteVersementService service;

  public CompteVersementController(CompteVersementService service) {
    this.service = service;
  }

  @GetMapping
  public CompteVersementReponse consulter(HttpServletRequest requete) {
    return CompteVersementReponse.depuis(
        service.estActif(), service.consulter(utilisateurId(requete)).orElse(null));
  }

  /** Cree le compte au besoin et rend le lien d'inscription chez le prestataire. */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public LienActivationReponse activer(HttpServletRequest requete) {
    return new LienActivationReponse(service.activer(ActeurCourant.depuis(requete)));
  }

  /** Page de retour : l'etat est relu chez le prestataire. */
  @PostMapping("/actualisation")
  public CompteVersementReponse actualiser(HttpServletRequest requete) {
    return CompteVersementReponse.depuis(
        service.estActif(), service.actualiser(utilisateurId(requete)).orElse(null));
  }

  private static Long utilisateurId(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
