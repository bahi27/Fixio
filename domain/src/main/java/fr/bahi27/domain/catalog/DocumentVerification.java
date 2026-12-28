package fr.bahi27.domain.catalog;

import fr.bahi27.domain.common.NomFichier;
import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import java.util.UUID;

/**
 * Document envoye par un artisan pour sa verification (Kbis, piece d'identite, attestation). Il est
 * range dans un espace prive, lu par l'administrateur seul, et supprime apres la decision. Seule
 * l'attestation d'assurance reste : elle s'envoie a tout moment et une nouvelle la remplace.
 */
public class DocumentVerification {

  public static final long TAILLE_MAX_OCTETS = 5L * 1024 * 1024;
  public static final int NOMBRE_MAX = 3;
  private static final String NOM_PAR_DEFAUT = "document";

  private final Long id;
  private final Long profilArtisanId;
  private final String nomFichier;
  private final String cleStockage;
  private final String typeMime;
  private final long tailleOctets;
  private final Instant envoyeLe;
  private final boolean assurance;
  private Instant supprimerApres;

  /** Nouveau document : le format vient du contenu, la cle de stockage est aleatoire. */
  public DocumentVerification(
      Long profilArtisanId,
      String nomOrigine,
      FormatDocument format,
      long tailleOctets,
      boolean assurance,
      Instant maintenant) {
    this(
        null,
        profilArtisanId,
        NomFichier.nettoyer(nomOrigine, NOM_PAR_DEFAUT),
        UUID.randomUUID().toString(),
        format.getTypeMime(),
        tailleOctets,
        assurance,
        maintenant,
        null);
  }

  /** Reconstitue un document deja enregistre. */
  public DocumentVerification(
      Long id,
      Long profilArtisanId,
      String nomFichier,
      String cleStockage,
      String typeMime,
      long tailleOctets,
      boolean assurance,
      Instant envoyeLe,
      Instant supprimerApres) {
    if (profilArtisanId == null) {
      throw new RegleMetierException("Le document doit etre rattache a un profil artisan");
    }
    verifierTaille(tailleOctets);
    this.id = id;
    this.profilArtisanId = profilArtisanId;
    this.nomFichier = nomFichier;
    this.cleStockage = cleStockage;
    this.typeMime = typeMime;
    this.tailleOctets = tailleOctets;
    this.assurance = assurance;
    this.envoyeLe = envoyeLe;
    this.supprimerApres = supprimerApres;
  }

  public static void verifierTaille(long tailleOctets) {
    if (tailleOctets <= 0) {
      throw new RegleMetierException("Le fichier est vide");
    }
    if (tailleOctets > TAILLE_MAX_OCTETS) {
      throw new RegleMetierException("Le fichier ne peut pas depasser 5 Mo");
    }
  }

  /** Un document s'envoie pendant l'attente de la decision, trois au plus. */
  public static void verifierEnvoi(StatutVerification statut, long documentsEnCours) {
    if (statut != StatutVerification.EN_ATTENTE) {
      throw new RegleMetierException(
          "Les documents s'envoient seulement pendant l'attente de la verification");
    }
    if (documentsEnCours >= NOMBRE_MAX) {
      throw new RegleMetierException("Trois documents au plus peuvent etre envoyes");
    }
  }

  /** Apres la decision, le document est garde le temps d'un recours ; l'attestation reste. */
  public void planifierSuppression(Instant date) {
    if (assurance) {
      return;
    }
    if (supprimerApres == null || date.isBefore(supprimerApres)) {
      supprimerApres = date;
    }
  }

  /** Ni l'attestation ni un document bientot supprime ne comptent dans la limite de trois. */
  public boolean estEnCours() {
    return !assurance && supprimerApres == null;
  }

  public Long getId() {
    return id;
  }

  public Long getProfilArtisanId() {
    return profilArtisanId;
  }

  public String getNomFichier() {
    return nomFichier;
  }

  public String getCleStockage() {
    return cleStockage;
  }

  public String getTypeMime() {
    return typeMime;
  }

  public long getTailleOctets() {
    return tailleOctets;
  }

  public boolean estAssurance() {
    return assurance;
  }

  public Instant getEnvoyeLe() {
    return envoyeLe;
  }

  public Instant getSupprimerApres() {
    return supprimerApres;
  }
}
