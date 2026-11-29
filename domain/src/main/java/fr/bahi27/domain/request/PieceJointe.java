package fr.bahi27.domain.request;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import java.util.UUID;

/**
 * Image jointe a une demande. Le fichier est range sous une cle aleatoire generee ici ; le nom
 * d'origine, nettoye, ne sert qu'a l'affichage et n'entre jamais dans un chemin.
 */
public class PieceJointe {

  public static final long TAILLE_MAX_OCTETS = 5L * 1024 * 1024;
  public static final int LONGUEUR_MAX_NOM = 100;
  private static final String NOM_PAR_DEFAUT = "image";

  private final Long id;
  private final Long demandeId;
  private final String nomFichier;
  private final String cleStockage;
  private final String typeMime;
  private final Long tailleOctets;
  private final Instant creeLe;
  private final Instant modifieLe;

  /** Nouvelle piece jointe : le format vient du contenu, jamais du nom ni du type annonce. */
  public PieceJointe(
      Long demandeId,
      String nomOrigine,
      FormatImage format,
      long tailleOctets,
      Instant maintenant) {
    this(
        null,
        demandeId,
        nettoyerNom(nomOrigine),
        UUID.randomUUID().toString(),
        exigerFormat(format).getTypeMime(),
        tailleOctets,
        maintenant,
        maintenant);
  }

  /** Reconstitue une piece jointe deja enregistree. */
  public PieceJointe(
      Long id,
      Long demandeId,
      String nomFichier,
      String cleStockage,
      String typeMime,
      Long tailleOctets,
      Instant creeLe,
      Instant modifieLe) {
    if (demandeId == null) {
      throw new RegleMetierException("La piece jointe doit etre rattachee a une demande");
    }
    verifierTaille(tailleOctets);
    this.id = id;
    this.demandeId = demandeId;
    this.nomFichier = nomFichier;
    this.cleStockage = cleStockage;
    this.typeMime = typeMime;
    this.tailleOctets = tailleOctets;
    this.creeLe = creeLe;
    this.modifieLe = modifieLe;
  }

  public static void verifierTaille(Long tailleOctets) {
    if (tailleOctets == null || tailleOctets <= 0) {
      throw new RegleMetierException("Le fichier est vide");
    }
    if (tailleOctets > TAILLE_MAX_OCTETS) {
      throw new RegleMetierException("Le fichier ne peut pas depasser 5 Mo");
    }
  }

  /**
   * Garde le dernier segment du nom et remplace tout caractere hors lettres, chiffres, espace,
   * point, tiret et souligne : le nom est affiche, il ne doit rien pouvoir injecter.
   */
  public static String nettoyerNom(String nomOrigine) {
    if (nomOrigine == null) {
      return NOM_PAR_DEFAUT;
    }
    String dernierSegment = nomOrigine.substring(dernierSeparateur(nomOrigine) + 1);
    StringBuilder nom = new StringBuilder();
    for (char caractere : dernierSegment.toCharArray()) {
      nom.append(estAutorise(caractere) ? caractere : '_');
    }
    String nomNettoye = retirerPointsDeTete(nom.toString().trim());
    if (nomNettoye.isEmpty()) {
      return NOM_PAR_DEFAUT;
    }
    if (nomNettoye.length() > LONGUEUR_MAX_NOM) {
      return nomNettoye.substring(nomNettoye.length() - LONGUEUR_MAX_NOM);
    }
    return nomNettoye;
  }

  private static int dernierSeparateur(String nom) {
    return Math.max(nom.lastIndexOf('/'), nom.lastIndexOf('\\'));
  }

  private static boolean estAutorise(char caractere) {
    return Character.isLetterOrDigit(caractere)
        || caractere == ' '
        || caractere == '.'
        || caractere == '-'
        || caractere == '_';
  }

  private static String retirerPointsDeTete(String nom) {
    int debut = 0;
    while (debut < nom.length() && nom.charAt(debut) == '.') {
      debut++;
    }
    return nom.substring(debut).trim();
  }

  private static FormatImage exigerFormat(FormatImage format) {
    if (format == null) {
      throw new RegleMetierException("Seules les images JPEG, PNG et WebP sont acceptees");
    }
    return format;
  }

  public Long getId() {
    return id;
  }

  public Long getDemandeId() {
    return demandeId;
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

  public Long getTailleOctets() {
    return tailleOctets;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getModifieLe() {
    return modifieLe;
  }
}
