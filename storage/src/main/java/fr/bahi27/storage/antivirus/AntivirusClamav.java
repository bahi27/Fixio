package fr.bahi27.storage.antivirus;

import fr.bahi27.domain.common.Antivirus;
import fr.bahi27.domain.common.AntivirusIndisponibleException;
import fr.bahi27.domain.common.RegleMetierException;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Analyse par le demon clamd, en TCP, avec la commande INSTREAM : le fichier est envoye par
 * morceaux prefixes de leur longueur, puis un morceau vide ; clamd repond "stream: OK" ou "stream:
 * &lt;nom&gt; FOUND". Toute autre reponse, ou une panne reseau, refuse le fichier.
 */
public class AntivirusClamav implements Antivirus {

  private static final int MORCEAU = 64 * 1024;
  private static final int REPONSE_MAX = 1024;

  private final String hote;
  private final int port;
  private final Duration delai;

  public AntivirusClamav(String hote, int port, Duration delai) {
    this.hote = hote;
    this.port = port;
    this.delai = delai;
  }

  @Override
  public void verifier(byte[] contenu) {
    String reponse = analyser(contenu);
    if (reponse.endsWith("FOUND")) {
      throw new RegleMetierException(REFUSE);
    }
    if (!reponse.endsWith(" OK")) {
      throw new AntivirusIndisponibleException("Reponse inattendue de clamd : " + reponse, null);
    }
  }

  private String analyser(byte[] contenu) {
    try (Socket socket = new Socket()) {
      socket.connect(new InetSocketAddress(hote, port), millis());
      socket.setSoTimeout(millis());
      envoyer(new DataOutputStream(socket.getOutputStream()), contenu);
      return lire(socket.getInputStream());
    } catch (IOException panne) {
      throw new AntivirusIndisponibleException("clamd injoignable", panne);
    }
  }

  private static void envoyer(DataOutputStream sortie, byte[] contenu) throws IOException {
    sortie.write("zINSTREAM\0".getBytes(StandardCharsets.US_ASCII));
    for (int debut = 0; debut < contenu.length; debut += MORCEAU) {
      int longueur = Math.min(MORCEAU, contenu.length - debut);
      sortie.writeInt(longueur);
      sortie.write(contenu, debut, longueur);
    }
    sortie.writeInt(0);
    sortie.flush();
  }

  /** La reponse se termine par un octet nul (commande prefixee par "z"). */
  private static String lire(InputStream entree) throws IOException {
    ByteArrayOutputStream reponse = new ByteArrayOutputStream();
    int octet;
    while ((octet = entree.read()) > 0 && reponse.size() < REPONSE_MAX) {
      reponse.write(octet);
    }
    return reponse.toString(StandardCharsets.US_ASCII).strip();
  }

  private int millis() {
    return Math.toIntExact(delai.toMillis());
  }
}
