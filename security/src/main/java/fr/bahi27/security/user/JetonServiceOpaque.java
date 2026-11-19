package fr.bahi27.security.user;

import fr.bahi27.domain.user.JetonService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/** Jeton opaque de 32 octets ; seule son empreinte SHA-256 est stockee. */
public class JetonServiceOpaque implements JetonService {

  private static final int TAILLE_OCTETS = 32;

  private final SecureRandom aleatoire = new SecureRandom();

  @Override
  public String generer() {
    byte[] octets = new byte[TAILLE_OCTETS];
    aleatoire.nextBytes(octets);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(octets);
  }

  @Override
  public String empreinte(String jeton) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] empreinte = digest.digest(jeton.getBytes(StandardCharsets.UTF_8));
      return Base64.getUrlEncoder().withoutPadding().encodeToString(empreinte);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 indisponible", e);
    }
  }
}
