package fr.bahi27.application.request;

import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.request.FileStorage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Stockage en memoire ; peut simuler une panne d'ecriture. */
public class FakeFileStorage implements FileStorage {

  private final Map<String, byte[]> fichiers = new HashMap<>();
  private boolean enPanne;

  @Override
  public void sauvegarder(String cle, InputStream contenu, String typeMime) {
    if (enPanne) {
      throw new UncheckedIOException(new IOException("disque plein"));
    }
    try {
      fichiers.put(cle, contenu.readAllBytes());
    } catch (IOException erreur) {
      throw new UncheckedIOException(erreur);
    }
  }

  @Override
  public InputStream lire(String cle) {
    byte[] contenu = fichiers.get(cle);
    if (contenu == null) {
      throw new RessourceIntrouvableException("Fichier introuvable");
    }
    return new ByteArrayInputStream(contenu);
  }

  @Override
  public void supprimer(String cle) {
    fichiers.remove(cle);
  }

  /** En memoire, tous les fichiers sont consideres comme anciens. */
  @Override
  public List<String> clesAnterieuresA(Instant limite, int maximum) {
    return fichiers.keySet().stream().sorted().limit(maximum).toList();
  }

  public void mettreEnPanne() {
    enPanne = true;
  }

  public int nombreFichiers() {
    return fichiers.size();
  }
}
