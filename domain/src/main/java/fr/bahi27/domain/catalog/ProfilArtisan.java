package fr.bahi27.domain.catalog;

import fr.bahi27.domain.common.RegleMetierException;
import java.text.Normalizer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ProfilArtisan {

  /** Une ville francaise tient largement dans 100 caracteres. */
  public static final int LONGUEUR_MAX_VILLE = 100;

  public static final int LONGUEUR_MIN_NOM_AFFICHAGE = 2;
  public static final int LONGUEUR_MAX_NOM_AFFICHAGE = 80;

  private final Long id;
  private final Long utilisateurId;
  private String nomAffichage;
  private String numeroSiret;
  private String villeIntervention;
  private String villeNormalisee;
  private String description;
  private boolean disponible;
  private StatutVerification statutVerification;
  private double noteMoyenne;
  private int nombreAvis;
  private final Instant creeLe;
  private Instant modifieLe;
  private final List<ArtisanSpecialite> specialites = new ArrayList<>();
  private SuiviVerification suivi;

  public ProfilArtisan(
      Long utilisateurId,
      String nomAffichage,
      String numeroSiret,
      String villeIntervention,
      String description) {
    this(
        null,
        utilisateurId,
        nomAffichage,
        NumeroSiret.valider(numeroSiret),
        villeIntervention,
        description,
        true,
        StatutVerification.EN_ATTENTE,
        0.0,
        0,
        Instant.now(),
        Instant.now(),
        List.of());
  }

  /** Reconstitue un profil deja enregistre, identifiant, statut, notes et dates compris. */
  public ProfilArtisan(
      Long id,
      Long utilisateurId,
      String nomAffichage,
      String numeroSiret,
      String villeIntervention,
      String description,
      boolean disponible,
      StatutVerification statutVerification,
      double noteMoyenne,
      int nombreAvis,
      Instant creeLe,
      Instant modifieLe,
      List<ArtisanSpecialite> specialites) {
    this(
        id,
        utilisateurId,
        nomAffichage,
        numeroSiret,
        villeIntervention,
        description,
        disponible,
        statutVerification,
        noteMoyenne,
        nombreAvis,
        creeLe,
        modifieLe,
        specialites,
        SuiviVerification.initial());
  }

  /** Reconstitue un profil avec le suivi de sa verification (annuaire, motif, decision). */
  public ProfilArtisan(
      Long id,
      Long utilisateurId,
      String nomAffichage,
      String numeroSiret,
      String villeIntervention,
      String description,
      boolean disponible,
      StatutVerification statutVerification,
      double noteMoyenne,
      int nombreAvis,
      Instant creeLe,
      Instant modifieLe,
      List<ArtisanSpecialite> specialites,
      SuiviVerification suivi) {
    if (utilisateurId == null) {
      throw new RegleMetierException("Le profil doit etre rattache a un utilisateur");
    }
    if (statutVerification == null) {
      throw new RegleMetierException("Le statut de verification est obligatoire");
    }
    if (noteMoyenne < 0 || noteMoyenne > 5) {
      throw new RegleMetierException("La note moyenne doit etre comprise entre 0 et 5");
    }
    if (nombreAvis < 0) {
      throw new RegleMetierException("Le nombre d'avis ne peut pas etre negatif");
    }
    this.id = id;
    this.utilisateurId = utilisateurId;
    this.nomAffichage = exigerNomAffichage(nomAffichage);
    // Nul seulement pour un compte supprime (anonymise) : voir anonymiser.
    this.numeroSiret = numeroSiret == null ? null : NumeroSiret.valider(numeroSiret);
    this.villeIntervention = exigerVille(villeIntervention);
    this.villeNormalisee = normaliserVille(villeIntervention);
    this.description = normaliserDescription(description);
    this.disponible = disponible;
    this.statutVerification = statutVerification;
    this.noteMoyenne = noteMoyenne;
    this.nombreAvis = nombreAvis;
    this.creeLe = creeLe;
    this.modifieLe = modifieLe;
    this.specialites.addAll(specialites);
    this.suivi = suivi == null ? SuiviVerification.initial() : suivi;
  }

  /**
   * Un profil verifie qui change de SIRET repasse en attente : l'identite juridique doit etre
   * controlee a nouveau.
   */
  public void changerSiret(String nouveauNumeroSiret) {
    this.numeroSiret = NumeroSiret.valider(nouveauNumeroSiret);
    if (statutVerification == StatutVerification.VERIFIE) {
      statutVerification = StatutVerification.EN_ATTENTE;
    }
    modifieLe = Instant.now();
  }

  /**
   * Resultat du controle du SIRET dans l'annuaire. Un etablissement ferme ne peut pas etre
   * enregistre : le profil serait refuse de toute facon.
   */
  public void noterResultatAnnuaire(ResultatAnnuaire resultat) {
    if (resultat == ResultatAnnuaire.FERME) {
      throw new RegleMetierException(
          "Cet etablissement est ferme selon l'Annuaire des entreprises");
    }
    suivi =
        new SuiviVerification(
            resultat == null ? ResultatAnnuaire.NON_CONTROLE : resultat,
            suivi.motifRefus(),
            suivi.decideLe());
  }

  /** Le nom d'affichage est public : il ne doit jamais contenir de coordonnees. */
  public void changerNomAffichage(String nouveauNomAffichage) {
    this.nomAffichage = exigerNomAffichage(nouveauNomAffichage);
    modifieLe = Instant.now();
  }

  public void modifierDescription(String nouvelleDescription) {
    this.description = normaliserDescription(nouvelleDescription);
    modifieLe = Instant.now();
  }

  /** La ville saisie est conservee pour l'affichage, la version normalisee sert a la recherche. */
  public void changerVilleIntervention(String nouvelleVilleIntervention) {
    this.villeIntervention = exigerVille(nouvelleVilleIntervention);
    this.villeNormalisee = normaliserVille(nouvelleVilleIntervention);
    modifieLe = Instant.now();
  }

  public void definirDisponibilite(boolean nouvelleDisponibilite) {
    this.disponible = nouvelleDisponibilite;
    modifieLe = Instant.now();
  }

  /** Le motif d'un refus est lu par l'artisan : il doit lui dire quoi corriger. */
  public static final int LONGUEUR_MIN_MOTIF = 5;

  public static final int LONGUEUR_MAX_MOTIF = 500;

  /** Seul un profil en attente peut etre verifie. */
  public void verifier() {
    verifier(Instant.now());
  }

  /** Decision de l'administrateur : l'ancien motif de refus disparait. */
  public void verifier(Instant maintenant) {
    if (statutVerification != StatutVerification.EN_ATTENTE) {
      throw new RegleMetierException("Seul un profil en attente peut etre verifie");
    }
    statutVerification = StatutVerification.VERIFIE;
    suivi = new SuiviVerification(suivi.annuaire(), null, maintenant);
    modifieLe = maintenant;
  }

  /** Seul un profil en attente peut etre refuse, et toujours avec un motif. */
  public void refuser(String motif, Instant maintenant) {
    if (statutVerification != StatutVerification.EN_ATTENTE) {
      throw new RegleMetierException("Seul un profil en attente peut etre refuse");
    }
    String motifNettoye = exigerMotif(motif);
    statutVerification = StatutVerification.REFUSE;
    suivi = new SuiviVerification(suivi.annuaire(), motifNettoye, maintenant);
    modifieLe = maintenant;
  }

  public static final String NOM_COMPTE_SUPPRIME = "Compte supprime";

  /**
   * Suppression du compte (RGPD) : le SIRET, le nom et la description disparaissent ; le profil
   * reste pour l'historique des offres et missions, hors de la recherche et des verifications.
   */
  public void anonymiser(Instant maintenant) {
    nomAffichage = NOM_COMPTE_SUPPRIME;
    numeroSiret = null;
    description = null;
    disponible = false;
    statutVerification = StatutVerification.REFUSE;
    suivi = new SuiviVerification(ResultatAnnuaire.NON_CONTROLE, NOM_COMPTE_SUPPRIME, maintenant);
    modifieLe = maintenant;
  }

  /** Moyenne et nombre des avis visibles, recalcules a chaque avis depose ou masque. */
  public void mettreAJourNotes(double moyenne, int nombre, Instant maintenant) {
    if (moyenne < 0 || moyenne > 5 || nombre < 0 || (nombre == 0 && moyenne != 0)) {
      throw new RegleMetierException("Note moyenne ou nombre d'avis invalide");
    }
    noteMoyenne = moyenne;
    nombreAvis = nombre;
    modifieLe = maintenant;
  }

  /** Apres un refus, l'artisan corrige son dossier puis demande un nouvel examen. */
  public void demanderReexamen(Instant maintenant) {
    if (statutVerification != StatutVerification.REFUSE) {
      throw new RegleMetierException("Seul un profil refuse peut demander un nouvel examen");
    }
    statutVerification = StatutVerification.EN_ATTENTE;
    suivi = new SuiviVerification(suivi.annuaire(), null, null);
    modifieLe = maintenant;
  }

  private static String exigerMotif(String motif) {
    String nettoye = motif == null ? "" : motif.trim().replaceAll("\\s+", " ");
    if (nettoye.length() < LONGUEUR_MIN_MOTIF || nettoye.length() > LONGUEUR_MAX_MOTIF) {
      throw new RegleMetierException(
          "Le motif du refus doit contenir de "
              + LONGUEUR_MIN_MOTIF
              + " a "
              + LONGUEUR_MAX_MOTIF
              + " caracteres");
    }
    return nettoye;
  }

  public void ajouterSpecialite(
      Long specialiteId, Long tarifHoraireIndicatifCentimes, int anneesExperience) {
    if (trouverSpecialite(specialiteId) != null) {
      throw new RegleMetierException("Cette specialite est deja associee au profil");
    }
    specialites.add(
        new ArtisanSpecialite(specialiteId, tarifHoraireIndicatifCentimes, anneesExperience));
    modifieLe = Instant.now();
  }

  public void modifierSpecialite(
      Long specialiteId, Long tarifHoraireIndicatifCentimes, int anneesExperience) {
    ArtisanSpecialite specialite = trouverSpecialite(specialiteId);
    if (specialite == null) {
      throw new RegleMetierException("Cette specialite n'est pas associee au profil");
    }
    specialite.modifier(tarifHoraireIndicatifCentimes, anneesExperience);
    modifieLe = Instant.now();
  }

  public void retirerSpecialite(Long specialiteId) {
    ArtisanSpecialite specialite = trouverSpecialite(specialiteId);
    if (specialite == null) {
      throw new RegleMetierException("Cette specialite n'est pas associee au profil");
    }
    specialites.remove(specialite);
    modifieLe = Instant.now();
  }

  /**
   * Normalise une ville pour la recherche : minuscules, sans accents, espaces nettoyes.
   *
   * <p>La ville saisie reste intacte pour l'affichage ; seule cette forme est indexee.
   */
  public static String normaliserVille(String ville) {
    String sansAccents =
        Normalizer.normalize(exigerVille(ville), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    return sansAccents.toLowerCase(Locale.ROOT);
  }

  private static String exigerNomAffichage(String nomAffichage) {
    if (nomAffichage == null || nomAffichage.isBlank()) {
      throw new RegleMetierException("Le nom d'affichage est obligatoire");
    }
    String nomNettoye = nomAffichage.trim().replaceAll("\\s+", " ");
    if (nomNettoye.length() < LONGUEUR_MIN_NOM_AFFICHAGE) {
      throw new RegleMetierException(
          "Le nom d'affichage doit contenir au moins "
              + LONGUEUR_MIN_NOM_AFFICHAGE
              + " caracteres");
    }
    if (nomNettoye.length() > LONGUEUR_MAX_NOM_AFFICHAGE) {
      throw new RegleMetierException(
          "Le nom d'affichage ne peut pas depasser " + LONGUEUR_MAX_NOM_AFFICHAGE + " caracteres");
    }
    return nomNettoye;
  }

  private static String exigerVille(String ville) {
    if (ville == null || ville.isBlank()) {
      throw new RegleMetierException("La ville d'intervention est obligatoire");
    }
    String villeNettoyee = ville.trim().replaceAll("\\s+", " ");
    if (villeNettoyee.length() > LONGUEUR_MAX_VILLE) {
      throw new RegleMetierException(
          "La ville d'intervention ne peut pas depasser " + LONGUEUR_MAX_VILLE + " caracteres");
    }
    return villeNettoyee;
  }

  private ArtisanSpecialite trouverSpecialite(Long specialiteId) {
    for (ArtisanSpecialite specialite : specialites) {
      if (specialite.getSpecialiteId().equals(specialiteId)) {
        return specialite;
      }
    }
    return null;
  }

  private static String normaliserDescription(String description) {
    if (description == null || description.isBlank()) {
      return null;
    }
    return description.trim();
  }

  public Long getId() {
    return id;
  }

  public Long getUtilisateurId() {
    return utilisateurId;
  }

  public String getNomAffichage() {
    return nomAffichage;
  }

  public String getNumeroSiret() {
    return numeroSiret;
  }

  public String getVilleIntervention() {
    return villeIntervention;
  }

  /** Forme normalisee utilisee pour la recherche et l'index ; jamais exposee telle quelle. */
  public String getVilleNormalisee() {
    return villeNormalisee;
  }

  public String getDescription() {
    return description;
  }

  public boolean estDisponible() {
    return disponible;
  }

  public StatutVerification getStatutVerification() {
    return statutVerification;
  }

  public boolean estVerifie() {
    return statutVerification == StatutVerification.VERIFIE;
  }

  public double getNoteMoyenne() {
    return noteMoyenne;
  }

  public int getNombreAvis() {
    return nombreAvis;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getModifieLe() {
    return modifieLe;
  }

  public SuiviVerification getSuivi() {
    return suivi;
  }

  public List<ArtisanSpecialite> getSpecialites() {
    return List.copyOf(specialites);
  }
}
