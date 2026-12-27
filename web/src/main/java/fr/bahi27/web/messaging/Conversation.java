package fr.bahi27.web.messaging;

import fr.bahi27.application.messaging.MessagerieService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;

/** Actions communes aux conversations vues par le client et par l'artisan. */
final class Conversation {

  private final MessagerieService service;
  private final boolean commeClient;

  Conversation(MessagerieService service, boolean commeClient) {
    this.service = service;
    this.commeClient = commeClient;
  }

  PageReponse<MessageReponse> lire(
      HttpServletRequest requete, Long missionId, int page, int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    Long moi = moi(requete);
    return PageReponse.depuis(
        service.lire(moi, commeClient, missionId, pageRequete),
        pageRequete,
        message -> MessageReponse.pour(moi, message));
  }

  MessageReponse ecrire(HttpServletRequest requete, Long missionId, MessageRequete corps) {
    Long moi = moi(requete);
    return MessageReponse.pour(moi, service.ecrire(moi, commeClient, missionId, corps.contenu()));
  }

  MessageReponse signaler(HttpServletRequest requete, Long missionId, Long messageId) {
    Long moi = moi(requete);
    return MessageReponse.pour(moi, service.signaler(moi, commeClient, missionId, messageId));
  }

  MessageReponse supprimer(HttpServletRequest requete, Long missionId, Long messageId) {
    Long moi = moi(requete);
    return MessageReponse.pour(moi, service.supprimer(moi, commeClient, missionId, messageId));
  }

  private static Long moi(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
