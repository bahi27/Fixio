package fr.bahi27.domain.user;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;

public class Adresse {

  private final Long id;
  private final Long utilisateurId;
  private final String rue;
  private final String codePostal;
  private final String ville;
  private final String pays;
  private final Instant creeLe;
  private boolean parDefaut;
  private Instant modifieLe;

  public Adresse(
      Long utilisateurId,
      String rue,
      String codePostal,
      String ville,
      String pays,
      boolean parDefaut) {
    this(
        null, utilisateurId, rue, codePostal, ville, pays, parDefaut, Instant.now(), Instant.now());
  }

  /** Reconstitue une adresse deja enregistree, identifiants et dates compris. */
  public Adresse(
      Long id,
      Long utilisateurId,
      String rue,
      String codePostal,
      String ville,
      String pays,
      boolean parDefaut,
      Instant creeLe,
      Instant modifieLe) {
    if (utilisateurId == null) {
      throw new RegleMetierException("L'adresse doit etre rattachee a un utilisateur");
    }
    this.id = id;
    this.utilisateurId = utilisateurId;
    this.rue = exigerTexte(rue, "La rue est obligatoire");
    this.codePostal = exigerTexte(codePostal, "Le code postal est obligatoire");
    this.ville = exigerTexte(ville, "La ville est obligatoire");
    this.pays = exigerTexte(pays, "Le pays est obligatoire");
    this.parDefaut = parDefaut;
    this.creeLe = creeLe;
    this.modifieLe = modifieLe;
  }

  /** Une adresse par defaut remplace la precedente, elle est pilotee par l'utilisateur. */
  public void marquerParDefaut() {
    this.parDefaut = true;
    this.modifieLe = Instant.now();
  }

  public void retirerParDefaut() {
    this.parDefaut = false;
    this.modifieLe = Instant.now();
  }

  private static String exigerTexte(String valeur, String messageErreur) {
    if (valeur == null || valeur.isBlank()) {
      throw new RegleMetierException(messageErreur);
    }
    return valeur.trim();
  }

  public Long getId() {
    return id;
  }

  public Long getUtilisateurId() {
    return utilisateurId;
  }

  public String getRue() {
    return rue;
  }

  public String getCodePostal() {
    return codePostal;
  }

  public String getVille() {
    return ville;
  }

  public String getPays() {
    return pays;
  }

  public boolean estParDefaut() {
    return parDefaut;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getModifieLe() {
    return modifieLe;
  }
}
