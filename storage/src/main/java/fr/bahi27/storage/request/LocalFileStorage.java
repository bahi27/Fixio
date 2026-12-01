package fr.bahi27.storage.request;

import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.request.FileStorage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Fichiers ranges a plat dans un seul dossier, chacun sous sa cle UUID. Toute cle qui n'est pas un
 * UUID est refusee avant de toucher au disque : aucun chemin ne peut sortir du dossier.
 */
public class LocalFileStorage implements FileStorage {

  private final Path dossier;

  public LocalFileStorage(Path dossier) {
    this.dossier = dossier.toAbsolutePath().normalize();
    try {
      Files.createDirectories(this.dossier);
    } catch (IOException erreur) {
      throw new UncheckedIOException("Dossier de stockage inutilisable", erreur);
    }
  }

  @Override
  public void sauvegarder(String cle, InputStream contenu, String typeMime) {
    try {
      Files.copy(contenu, chemin(cle));
    } catch (IOException erreur) {
      throw new UncheckedIOException("Ecriture du fichier impossible", erreur);
    }
  }

  @Override
  public InputStream lire(String cle) {
    try {
      return Files.newInputStream(chemin(cle));
    } catch (NoSuchFileException absent) {
      throw new RessourceIntrouvableException("Fichier introuvable");
    } catch (IOException erreur) {
      throw new UncheckedIOException("Lecture du fichier impossible", erreur);
    }
  }

  /** Supprimer un fichier deja absent n'est pas une erreur : le resultat attendu est atteint. */
  @Override
  public void supprimer(String cle) {
    try {
      Files.deleteIfExists(chemin(cle));
    } catch (IOException erreur) {
      throw new UncheckedIOException("Suppression du fichier impossible", erreur);
    }
  }

  private Path chemin(String cle) {
    if (!estUnUuid(cle)) {
      throw new IllegalArgumentException("Cle de stockage invalide");
    }
    Path chemin = dossier.resolve(cle).normalize();
    // Seconde barriere : meme une cle valide ne doit jamais resoudre hors du dossier.
    if (!dossier.equals(chemin.getParent())) {
      throw new IllegalArgumentException("Cle de stockage invalide");
    }
    return chemin;
  }

  private static boolean estUnUuid(String cle) {
    if (cle == null) {
      return false;
    }
    try {
      return UUID.fromString(cle).toString().equals(cle);
    } catch (IllegalArgumentException formatInvalide) {
      return false;
    }
  }
}
