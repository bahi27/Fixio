package fr.bahi27.web.notification;

import fr.bahi27.application.notification.CentreNotificationsService;
import fr.bahi27.application.notification.NotificationLue;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Notifications et choix des emails de l'utilisateur connecte : roles CLIENT et ARTISAN. */
@RestController
@RequestMapping("/api/utilisateurs/moi")
public class NotificationsController {

  private final CentreNotificationsService service;

  public NotificationsController(CentreNotificationsService service) {
    this.service = service;
  }

  @GetMapping("/notifications")
  public PageReponse<NotificationReponse> lister(
      HttpServletRequest requete,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        service.lister(moi(requete), pageRequete),
        pageRequete,
        (NotificationLue lue) -> NotificationReponse.depuis(lue));
  }

  @GetMapping("/notifications/non-lues")
  public NonLuesReponse compterNonLues(HttpServletRequest requete) {
    return new NonLuesReponse(service.compterNonLues(moi(requete)));
  }

  @PostMapping("/notifications/{notificationId}/lue")
  public NotificationReponse marquerLue(
      HttpServletRequest requete, @PathVariable Long notificationId) {
    return NotificationReponse.depuis(service.marquerLue(moi(requete), notificationId));
  }

  @PostMapping("/notifications/lues")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void toutMarquerLu(HttpServletRequest requete) {
    service.toutMarquerLu(moi(requete));
  }

  @GetMapping("/preferences-notification")
  public PreferencesReponse lirePreferences(HttpServletRequest requete) {
    return PreferencesReponse.depuis(service.lirePreferences(moi(requete)));
  }

  @PutMapping("/preferences-notification")
  public PreferencesReponse choisir(
      HttpServletRequest requete, @Valid @RequestBody PreferencesRequete corps) {
    return PreferencesReponse.depuis(
        service.choisir(moi(requete), corps.offres(), corps.messages(), corps.missions()));
  }

  private static Long moi(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
