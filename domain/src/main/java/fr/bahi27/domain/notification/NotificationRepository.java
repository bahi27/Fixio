package fr.bahi27.domain.notification;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.time.Instant;
import java.util.Optional;

/** Port de persistance des notifications. */
public interface NotificationRepository {

  Notification sauvegarder(Notification notification);

  Optional<Notification> trouverParId(Long id);

  /** Notifications d'un utilisateur, les plus recentes d'abord. */
  PageResultat<Notification> trouverParUtilisateur(Long utilisateurId, PageRequete page);

  long compterNonLues(Long utilisateurId);

  boolean existeNonLue(Long utilisateurId, TypeNotification type, Long cibleId);

  void marquerToutesLues(Long utilisateurId, Instant maintenant);

  /** Un message supprime ou masque emporte ses notifications : elles ne renvoient plus a rien. */
  void supprimerParObjet(TypeNotification type, Long objetId);

  /** Suppression du compte : ses notifications disparaissent. */
  void supprimerParUtilisateur(Long utilisateurId);
}
