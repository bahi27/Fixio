package fr.bahi27.application.notification;

import fr.bahi27.domain.common.Courriel;
import fr.bahi27.domain.common.MessageCourriel;
import java.util.ArrayList;
import java.util.List;

/** Garde les emails au lieu de les envoyer. */
public class FauxCourriel implements Courriel {

  private final List<MessageCourriel> envoyes = new ArrayList<>();

  @Override
  public void envoyer(MessageCourriel message) {
    envoyes.add(message);
  }

  public List<MessageCourriel> envoyes() {
    return envoyes;
  }

  public MessageCourriel dernier() {
    return envoyes.getLast();
  }

  /** Le jeton en clair, tel qu'il figure dans le fragment du lien du dernier email. */
  public String dernierJeton() {
    String corps = dernier().corps();
    int debut = corps.indexOf("#jeton=") + "#jeton=".length();
    return corps.substring(debut).split("\\s")[0];
  }
}
