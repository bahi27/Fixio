package fr.bahi27.storage.antivirus;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.Antivirus;
import fr.bahi27.domain.common.AntivirusIndisponibleException;
import fr.bahi27.domain.common.RegleMetierException;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Un faux clamd local rejoue le protocole INSTREAM : commande, morceaux, morceau vide. */
class AntivirusClamavTest {

  private static final Duration DELAI = Duration.ofSeconds(2);

  private final AtomicReference<byte[]> recu = new AtomicReference<>();
  private ServerSocket serveur;

  @AfterEach
  void arreter() throws IOException {
    if (serveur != null) {
      serveur.close();
    }
  }

  @Test
  void un_fichier_sain_passe_et_arrive_entier_par_morceaux() throws Exception {
    byte[] contenu = new byte[150_000];
    contenu[149_999] = 7;
    Antivirus antivirus = clamdQuiRepond("stream: OK");

    assertDoesNotThrow(() -> antivirus.verifier(contenu));
    assertArrayEquals(contenu, attendreRecu());
  }

  @Test
  void un_fichier_infecte_est_refuse_sans_nommer_le_virus() throws Exception {
    Antivirus antivirus = clamdQuiRepond("stream: Eicar-Test-Signature FOUND");

    RegleMetierException refus =
        assertThrows(RegleMetierException.class, () -> antivirus.verifier(new byte[] {1}));
    assertEquals(Antivirus.REFUSE, refus.getMessage());
  }

  @Test
  void une_erreur_de_clamd_ou_un_demon_absent_refusent_le_fichier() throws Exception {
    Antivirus enErreur = clamdQuiRepond("INSTREAM size limit exceeded. ERROR");
    assertThrows(AntivirusIndisponibleException.class, () -> enErreur.verifier(new byte[] {1}));

    int portLibre;
    try (ServerSocket libre = new ServerSocket(0)) {
      portLibre = libre.getLocalPort();
    }
    Antivirus absent = new AntivirusClamav("127.0.0.1", portLibre, DELAI);
    assertThrows(AntivirusIndisponibleException.class, () -> absent.verifier(new byte[] {1}));
  }

  @Test
  void l_adaptateur_inactif_laisse_tout_passer() {
    assertDoesNotThrow(() -> new AntivirusInactif().verifier(new byte[] {1}));
  }

  private Antivirus clamdQuiRepond(String reponse) throws IOException {
    serveur = new ServerSocket(0);
    Thread.ofVirtual().start(() -> servir(reponse));
    return new AntivirusClamav("127.0.0.1", serveur.getLocalPort(), DELAI);
  }

  private void servir(String reponse) {
    try (Socket client = serveur.accept()) {
      DataInputStream entree = new DataInputStream(client.getInputStream());
      byte[] commande = entree.readNBytes("zINSTREAM\0".length());
      assertEquals("zINSTREAM\0", new String(commande, StandardCharsets.US_ASCII));
      ByteArrayOutputStream fichier = new ByteArrayOutputStream();
      for (int taille = entree.readInt(); taille > 0; taille = entree.readInt()) {
        fichier.write(entree.readNBytes(taille));
      }
      recu.set(fichier.toByteArray());
      client.getOutputStream().write((reponse + "\0").getBytes(StandardCharsets.US_ASCII));
    } catch (IOException ferme) {
      // Le test est termine.
    }
  }

  private byte[] attendreRecu() throws InterruptedException {
    for (int essai = 0; essai < 100 && recu.get() == null; essai++) {
      Thread.sleep(10);
    }
    return recu.get();
  }
}
