package fr.bahi27.domain.payment;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;

/**
 * Compte de l'artisan chez le prestataire, qui recoit ses versements. Aucune donnee d'identite ni
 * bancaire ici : seulement l'identifiant du compte et son etat.
 */
public class CompteVersement {

  private final Long id;
  private final Long profilArtisanId;
  private final String compteExterne;
  private EtatCompteVersement etat;
  private final Instant creeLe;
  private Instant etatLe;

  public static CompteVersement ouvrir(
      Long profilArtisanId, String compteExterne, Instant maintenant) {
    return new CompteVersement(
        null,
        profilArtisanId,
        compteExterne,
        EtatCompteVersement.EN_ATTENTE,
        maintenant,
        maintenant);
  }

  /** Reconstitue un compte deja enregistre. */
  public CompteVersement(
      Long id,
      Long profilArtisanId,
      String compteExterne,
      EtatCompteVersement etat,
      Instant creeLe,
      Instant etatLe) {
    if (profilArtisanId == null || compteExterne == null || compteExterne.isBlank()) {
      throw new RegleMetierException("Un compte de versement exige un artisan et un identifiant");
    }
    if (etat == null || creeLe == null || etatLe == null) {
      throw new RegleMetierException("Un compte de versement exige un etat et ses dates");
    }
    this.id = id;
    this.profilArtisanId = profilArtisanId;
    this.compteExterne = compteExterne;
    this.etat = etat;
    this.creeLe = creeLe;
    this.etatLe = etatLe;
  }

  /** Etat lu chez le prestataire ; faux si rien ne change. */
  public boolean changerEtat(EtatCompteVersement nouvelEtat, Instant maintenant) {
    if (nouvelEtat == null || nouvelEtat == etat) {
      return false;
    }
    this.etat = nouvelEtat;
    this.etatLe = maintenant;
    return true;
  }

  public boolean estActif() {
    return etat == EtatCompteVersement.ACTIF;
  }

  public Long getId() {
    return id;
  }

  public Long getProfilArtisanId() {
    return profilArtisanId;
  }

  public String getCompteExterne() {
    return compteExterne;
  }

  public EtatCompteVersement getEtat() {
    return etat;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getEtatLe() {
    return etatLe;
  }
}
