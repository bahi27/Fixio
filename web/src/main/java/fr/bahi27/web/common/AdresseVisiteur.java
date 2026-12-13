package fr.bahi27.web.common;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.HexFormat;

/**
 * Identifie un visiteur anonyme par son adresse IP.
 *
 * <p>Un abonne IPv6 dispose d'un bloc /64 entier : toutes ses adresses comptent pour un visiteur,
 * sinon il lui suffirait d'en changer a chaque essai.
 */
public final class AdresseVisiteur {

  private static final int OCTETS_PREFIXE_IPV6 = 8;

  private AdresseVisiteur() {}

  public static String cle(String adresseIp) {
    if (adresseIp == null || !adresseIp.contains(":")) {
      return String.valueOf(adresseIp);
    }
    try {
      // Une adresse ecrite en chiffres ne declenche aucune recherche DNS.
      InetAddress adresse = InetAddress.getByName(adresseIp);
      if (!(adresse instanceof Inet6Address)) {
        return adresse.getHostAddress();
      }
      byte[] prefixe = Arrays.copyOf(adresse.getAddress(), OCTETS_PREFIXE_IPV6);
      return HexFormat.of().formatHex(prefixe) + "/64";
    } catch (UnknownHostException adresseIllisible) {
      return adresseIp;
    }
  }
}
