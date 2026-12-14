package fr.bahi27.app.paiement;

import fr.bahi27.domain.common.RegleMetierException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Signature d'un webhook Stripe : en-tete {@code t=horodatage,v1=signature}, HMAC-SHA256 de {@code
 * horodatage.corps} avec le secret du point de terminaison. Un horodatage trop ancien est refuse,
 * pour qu'un evenement intercepte ne puisse pas etre rejoue plus tard.
 */
public class SignatureStripe {

  static final String INVALIDE = "Signature du webhook invalide";
  static final Duration TOLERANCE = Duration.ofMinutes(5);

  private final byte[] secret;

  public SignatureStripe(String secret) {
    this.secret = secret.getBytes(StandardCharsets.UTF_8);
  }

  public void verifier(String corps, String entete, Instant maintenant) {
    if (corps == null || entete == null) {
      throw new RegleMetierException(INVALIDE);
    }
    long horodatage = horodatage(entete);
    Instant signeLe = Instant.ofEpochSecond(horodatage);
    if (Duration.between(signeLe, maintenant).abs().compareTo(TOLERANCE) > 0) {
      throw new RegleMetierException(INVALIDE);
    }
    byte[] attendue = signer(horodatage + "." + corps);
    boolean valide = valeurs(entete, "v1").stream().anyMatch(recue -> egales(attendue, recue));
    if (!valide) {
      throw new RegleMetierException(INVALIDE);
    }
  }

  /** Signature d'un corps, comme Stripe la calcule : utile aux tests et au diagnostic. */
  public String signerEntete(String corps, Instant signeLe) {
    long horodatage = signeLe.getEpochSecond();
    return "t=" + horodatage + ",v1=" + HexFormat.of().formatHex(signer(horodatage + "." + corps));
  }

  private byte[] signer(String charge) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(secret, "HmacSHA256"));
      return mac.doFinal(charge.getBytes(StandardCharsets.UTF_8));
    } catch (GeneralSecurityException impossible) {
      throw new IllegalStateException("HmacSHA256 indisponible", impossible);
    }
  }

  private static long horodatage(String entete) {
    List<String> valeurs = valeurs(entete, "t");
    try {
      return Long.parseLong(valeurs.getFirst());
    } catch (RuntimeException illisible) {
      throw new RegleMetierException(INVALIDE);
    }
  }

  private static List<String> valeurs(String entete, String cle) {
    return java.util.Arrays.stream(entete.split(","))
        .map(String::strip)
        .filter(partie -> partie.startsWith(cle + "="))
        .map(partie -> partie.substring(cle.length() + 1))
        .toList();
  }

  /** Comparaison en temps constant : la duree ne revele pas la bonne signature. */
  private static boolean egales(byte[] attendue, String recue) {
    try {
      return MessageDigest.isEqual(attendue, HexFormat.of().parseHex(recue));
    } catch (IllegalArgumentException illisible) {
      return false;
    }
  }
}
