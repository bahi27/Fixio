package fr.bahi27.web.messaging;

import fr.bahi27.application.messaging.MessagerieService;
import fr.bahi27.web.common.PageReponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Conversation d'une mission, cote artisan : role ARTISAN, ses missions seulement. */
@RestController
@RequestMapping("/api/artisans/moi/missions/{missionId}/messages")
public class MessagesArtisanController {

  private final Conversation conversation;

  public MessagesArtisanController(MessagerieService service) {
    this.conversation = new Conversation(service, false);
  }

  @GetMapping
  public PageReponse<MessageReponse> lire(
      HttpServletRequest requete,
      @PathVariable Long missionId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    return conversation.lire(requete, missionId, page, taille);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public MessageReponse ecrire(
      HttpServletRequest requete,
      @PathVariable Long missionId,
      @Valid @RequestBody MessageRequete corps) {
    return conversation.ecrire(requete, missionId, corps);
  }

  @PostMapping("/{messageId}/signalement")
  public MessageReponse signaler(
      HttpServletRequest requete, @PathVariable Long missionId, @PathVariable Long messageId) {
    return conversation.signaler(requete, missionId, messageId);
  }

  @DeleteMapping("/{messageId}")
  public MessageReponse supprimer(
      HttpServletRequest requete, @PathVariable Long missionId, @PathVariable Long messageId) {
    return conversation.supprimer(requete, missionId, messageId);
  }
}
