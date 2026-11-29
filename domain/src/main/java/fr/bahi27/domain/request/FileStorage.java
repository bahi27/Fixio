package fr.bahi27.domain.request;

import java.io.InputStream;

/** Stockage des fichiers envoyes, adresses uniquement par une cle generee par le serveur. */
public interface FileStorage {

  void sauvegarder(String cle, InputStream contenu, String typeMime);

  InputStream lire(String cle);

  void supprimer(String cle);
}
