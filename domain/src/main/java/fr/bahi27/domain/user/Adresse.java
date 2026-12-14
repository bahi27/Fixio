package fr.bahi27.domain.user;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;

public class Adresse {

  private final Long id;
  private final Long utilisateurId;
  private String rue;
  private final String codePostal;
  private final String ville;
  private final String pays;
  private final Instant creeLe;
  private boolean parDefaut;
  private Instant modifieLe;
  private Instant supprimeeLe;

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

  /** Reconstitue une adresse enregistree et non supprimee. */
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
    this(id, utilisateurId, rue, codePostal, ville, pays, parDefaut, creeLe, modifieLe, null);
  }

  /** Reconstitue une adresse deja enregistree, supprimee ou non. */
  public Adresse(
      Long id,
      Long utilisateurId,
      String rue,
      String codePostal,
      String ville,
      String pays,
      boolean parDefaut,
      Instant creeLe,
      Instant modifieLe,
      Instant supprimeeLe) {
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
    this.supprimeeLe = supprimeeLe;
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

  /**
   * Suppression douce : l'adresse disparait pour son proprietaire mais reste lisible par une
   * acceptation en cours, qui en copie le contenu dans la mission.
   */
  public void supprimer(Instant maintenant) {
    if (estSupprimee()) {
      throw new RegleMetierException("Cette adresse est deja supprimee");
    }
    this.parDefaut = false;
    this.supprimeeLe = maintenant;
    this.modifieLe = maintenant;
  }

  public static final String RUE_SUPPRIMEE = "Adresse supprimee";

  /** Suppression du compte : la rue est effacee et l'adresse supprimee si elle ne l'etait pas. */
  public void anonymiser(Instant maintenant) {
    rue = RUE_SUPPRIMEE;
    parDefaut = false;
    if (supprimeeLe == null) {
      supprimeeLe = maintenant;
    }
    modifieLe = maintenant;
  }

  public boolean estSupprimee() {
    return supprimeeLe != null;
  }

  public boolean appartientA(Long autreUtilisateurId) {
    return utilisateurId.equals(autreUtilisateurId);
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

  public Instant getSupprimeeLe() {
    return supprimeeLe;
  }
}
