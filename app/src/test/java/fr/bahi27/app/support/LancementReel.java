package fr.bahi27.app.support;

import fr.bahi27.app.Bahi27Application;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Lance la vraie classe principale dans une autre JVM, avec exactement les variables donnees :
 * aucune variable du build ne s'y ajoute.
 */
public final class LancementReel {

  private static final long ATTENTE_SECONDES = 60;

  private LancementReel() {}

  public static Resultat demarrer(List<String> options, Map<String, String> variables)
      throws IOException, InterruptedException {
    Path journal = Files.createTempFile("lancement", ".txt");
    List<String> commande = new ArrayList<>();
    commande.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
    commande.addAll(List.of("-cp", System.getProperty("java.class.path")));
    commande.add(Bahi27Application.class.getName());
    commande.addAll(options);
    ProcessBuilder constructeur = new ProcessBuilder(commande).redirectErrorStream(true);
    constructeur.environment().clear();
    constructeur.environment().putAll(variables);
    Process processus = constructeur.redirectOutput(journal.toFile()).start();
    boolean arrete = processus.waitFor(ATTENTE_SECONDES, TimeUnit.SECONDS);
    if (!arrete) {
      processus.destroyForcibly();
    }
    String sortie = Files.readString(journal, StandardCharsets.UTF_8);
    return new Resultat(arrete ? processus.exitValue() : -1, sortie);
  }

  /** Code de sortie (-1 si le processus ne s'est pas arrete seul) et sortie complete. */
  public record Resultat(int code, String sortie) {}
}
