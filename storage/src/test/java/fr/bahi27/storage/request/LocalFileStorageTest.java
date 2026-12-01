package fr.bahi27.storage.request;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RessourceIntrouvableException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalFileStorageTest {

  private static final byte[] CONTENU = "contenu de test".getBytes(StandardCharsets.UTF_8);

  @TempDir Path dossierTemporaire;

  @Test
  void unFichierSauvegardeSeRelitPuisSeSupprime() throws IOException {
    LocalFileStorage stockage = new LocalFileStorage(dossierTemporaire);
    String cle = UUID.randomUUID().toString();

    stockage.sauvegarder(cle, new ByteArrayInputStream(CONTENU), "image/png");

    try (InputStream lu = stockage.lire(cle)) {
      assertArrayEquals(CONTENU, lu.readAllBytes());
    }
    assertTrue(Files.exists(dossierTemporaire.resolve(cle)));
    stockage.supprimer(cle);
    assertFalse(Files.exists(dossierTemporaire.resolve(cle)));
  }

  @Test
  void leDossierEstCreeAuPremierEnvoiSeulement() {
    Path sousDossier = dossierTemporaire.resolve("a/b");
    LocalFileStorage stockage = new LocalFileStorage(sousDossier);

    assertFalse(Files.exists(sousDossier));
    stockage.sauvegarder(
        UUID.randomUUID().toString(), new ByteArrayInputStream(CONTENU), "image/png");

    assertTrue(Files.isDirectory(sousDossier));
  }

  @Test
  void unFichierAbsentEstIntrouvable() {
    LocalFileStorage stockage = new LocalFileStorage(dossierTemporaire);

    assertThrows(
        RessourceIntrouvableException.class, () -> stockage.lire(UUID.randomUUID().toString()));
  }

  @Test
  void supprimerUnFichierAbsentNeLevePasDErreur() {
    LocalFileStorage stockage = new LocalFileStorage(dossierTemporaire);

    stockage.supprimer(UUID.randomUUID().toString());
  }

  @Test
  void unCheminQuiRemonteEstRefuseSansToucherAuDisque() throws IOException {
    Path secret = Files.writeString(dossierTemporaire.resolve("secret.txt"), "secret");
    LocalFileStorage stockage = new LocalFileStorage(dossierTemporaire.resolve("stockage"));

    assertThrows(IllegalArgumentException.class, () -> stockage.lire("../secret.txt"));
    assertThrows(IllegalArgumentException.class, () -> stockage.supprimer("../secret.txt"));
    assertThrows(
        IllegalArgumentException.class,
        () -> stockage.sauvegarder("../ecrase.txt", new ByteArrayInputStream(CONTENU), "x"));
    assertTrue(Files.exists(secret));
    assertFalse(Files.exists(dossierTemporaire.resolve("ecrase.txt")));
  }

  @Test
  void unNomDeFichierHostileEstRefuse() {
    LocalFileStorage stockage = new LocalFileStorage(dossierTemporaire);

    for (String cle :
        new String[] {
          "/etc/passwd",
          "..",
          "photo.png",
          "a/../" + UUID.randomUUID(),
          UUID.randomUUID() + "/../x",
          UUID.randomUUID().toString().toUpperCase(),
          "",
          null
        }) {
      assertThrows(IllegalArgumentException.class, () -> stockage.lire(cle), "cle : " + cle);
    }
  }

  @Test
  void uneCleDejaUtiliseeNEcrasePasLeFichier() throws IOException {
    LocalFileStorage stockage = new LocalFileStorage(dossierTemporaire);
    String cle = UUID.randomUUID().toString();
    stockage.sauvegarder(cle, new ByteArrayInputStream(CONTENU), "image/png");

    assertThrows(
        UncheckedIOException.class,
        () -> stockage.sauvegarder(cle, new ByteArrayInputStream(new byte[] {1}), "image/png"));
    assertArrayEquals(CONTENU, Files.readAllBytes(dossierTemporaire.resolve(cle)));
  }

  @Test
  void unDossierInutilisableEstSignale() throws IOException {
    Path fichier = Files.writeString(dossierTemporaire.resolve("fichier"), "x");

    LocalFileStorage stockage = new LocalFileStorage(fichier.resolve("sous"));

    assertThrows(
        UncheckedIOException.class,
        () ->
            stockage.sauvegarder(
                UUID.randomUUID().toString(), new ByteArrayInputStream(CONTENU), "image/png"));
  }
}
