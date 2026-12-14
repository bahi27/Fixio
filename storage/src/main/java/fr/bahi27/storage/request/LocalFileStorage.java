package fr.bahi27.storage.request;

import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.request.FileStorage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Fichiers ranges a plat dans un seul dossier, chacun sous sa cle UUID. Toute cle qui n'est pas un
 * UUID est refusee avant de toucher au disque : aucun chemin ne peut sortir du dossier.
 */
public class LocalFileStorage implements FileStorage {

  private final Path dossier;

  public LocalFileStorage(Path dossier) {
    this.dossier = dossier.toAbsolutePath().normalize();
  }

  @Override
  public void sauvegarder(String cle, InputStream contenu, String typeMime) {
    Path destination = chemin(cle);
    try {
      // Cree au premier envoi : un demarrage sans aucun fichier ne touche pas au disque.
      Files.createDirectories(dossier);
      Files.copy(contenu, destination);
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

  /**
   * Fichiers du dossier lui-meme (pas des sous-dossiers), nommes par une cle valide et modifies
   * avant la limite. Un dossier encore absent ne contient aucun fichier.
   */
  @Override
  public List<String> clesAnterieuresA(Instant limite, int maximum) {
    if (!Files.isDirectory(dossier)) {
      return List.of();
    }
    try (Stream<Path> fichiers = Files.list(dossier)) {
      return fichiers
          .filter(fichier -> estUnUuid(fichier.getFileName().toString()))
          .filter(fichier -> modifieAvant(fichier, limite))
          .map(fichier -> fichier.getFileName().toString())
          .sorted()
          .limit(maximum)
          .toList();
    } catch (IOException erreur) {
      throw new UncheckedIOException("Lecture du dossier impossible", erreur);
    }
  }

  private static boolean modifieAvant(Path fichier, Instant limite) {
    try {
      return Files.isRegularFile(fichier, LinkOption.NOFOLLOW_LINKS)
          && Files.getLastModifiedTime(fichier).toInstant().isBefore(limite);
    } catch (IOException disparuEntreTemps) {
      return false;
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
