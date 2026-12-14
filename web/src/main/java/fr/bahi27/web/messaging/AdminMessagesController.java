package fr.bahi27.web.messaging;

import fr.bahi27.application.messaging.ModerationMessagesService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.web.common.ActeurCourant;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Moderation des messages signales par l'ADMIN : file d'attente, masquage, classement. */
@RestController
@RequestMapping("/api/admin/messages")
public class AdminMessagesController {

  private final ModerationMessagesService service;

  public AdminMessagesController(ModerationMessagesService service) {
    this.service = service;
  }

  @GetMapping("/signales")
  public PageReponse<MessageSignaleReponse> listerSignales(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        service.listerSignales(pageRequete), pageRequete, MessageSignaleReponse::depuis);
  }

  @PostMapping("/{messageId}/masquer")
  public MessageSignaleReponse masquer(HttpServletRequest requete, @PathVariable Long messageId) {
    return MessageSignaleReponse.depuis(service.masquer(ActeurCourant.depuis(requete), messageId));
  }

  @PostMapping("/{messageId}/classer")
  public MessageSignaleReponse classer(HttpServletRequest requete, @PathVariable Long messageId) {
    return MessageSignaleReponse.depuis(service.classer(ActeurCourant.depuis(requete), messageId));
  }
}
