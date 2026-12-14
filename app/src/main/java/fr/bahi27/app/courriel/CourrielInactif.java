package fr.bahi27.app.courriel;

import fr.bahi27.domain.common.Courriel;
import fr.bahi27.domain.common.MessageCourriel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** N'envoie rien ; seul le sujet est journalise, jamais l'adresse ni le lien. */
public class CourrielInactif implements Courriel {

  private static final Logger LOG = LoggerFactory.getLogger(CourrielInactif.class);

  @Override
  public void envoyer(MessageCourriel message) {
    LOG.debug("Email non envoye (mode inactif) : {}", message.sujet());
  }
}
