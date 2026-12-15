package fr.bahi27.security.user;

import fr.bahi27.domain.user.JetonService;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Jeton opaque de 32 octets ; seule son empreinte SHA-256 est stockee. */
public class JetonServiceOpaque implements JetonService {

  private static final int TAILLE_OCTETS = 32;
  private static final String ALGORITHME_CSRF = "HmacSHA256";

  /** Distingue ce calcul de tout autre usage du jeton de session. */
  private static final String USAGE_CSRF = "bahi27-csrf-v1";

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

  @Override
  public String jetonCsrf(String jeton) {
    try {
      Mac mac = Mac.getInstance(ALGORITHME_CSRF);
      mac.init(new SecretKeySpec(jeton.getBytes(StandardCharsets.UTF_8), ALGORITHME_CSRF));
      byte[] signature = mac.doFinal(USAGE_CSRF.getBytes(StandardCharsets.UTF_8));
      return Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("HmacSHA256 indisponible", e);
    }
  }
}
