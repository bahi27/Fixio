package fr.bahi27.app.courriel;

import fr.bahi27.domain.common.Courriel;
import fr.bahi27.domain.common.MessageCourriel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Developpement : l'email est ecrit dans les journaux au lieu d'etre envoye, pour suivre les liens
 * de confirmation sans serveur SMTP. Refuse hors du profil dev (VerificationVariablesObligatoires).
 */
public class CourrielJournal implements Courriel {

  private static final Logger LOG = LoggerFactory.getLogger(CourrielJournal.class);

  @Override
  public void envoyer(MessageCourriel message) {
    LOG.info(
        "Email (non envoye, mode journal) a {} : {}\n{}",
        message.destinataire(),
        message.sujet(),
        message.corps());
  }
}
