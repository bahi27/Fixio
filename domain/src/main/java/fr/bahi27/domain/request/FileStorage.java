package fr.bahi27.domain.request;

import java.io.InputStream;
import java.time.Instant;
import java.util.List;

/** Stockage des fichiers envoyes, adresses uniquement par une cle generee par le serveur. */
public interface FileStorage {

  void sauvegarder(String cle, InputStream contenu, String typeMime);

  InputStream lire(String cle);

  void supprimer(String cle);

  /** Cles des fichiers ecrits avant la limite, au plus "maximum" : pour retrouver les orphelins. */
  List<String> clesAnterieuresA(Instant limite, int maximum);
}
