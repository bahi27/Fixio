package fr.bahi27.web.user;

import fr.bahi27.domain.user.Adresse;
import java.time.Instant;

/** Vue d'une adresse de l'utilisateur connecte. */
public record AdresseReponse(
    Long id,
    String rue,
    String codePostal,
    String ville,
    String pays,
    boolean parDefaut,
    Instant creeLe) {

  public static AdresseReponse depuis(Adresse adresse) {
    return new AdresseReponse(
        adresse.getId(),
        adresse.getRue(),
        adresse.getCodePostal(),
        adresse.getVille(),
        adresse.getPays(),
        adresse.estParDefaut(),
        adresse.getCreeLe());
  }
}
