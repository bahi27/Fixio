package fr.bahi27.domain.request;

import fr.bahi27.domain.common.QuotaAtteintException;
import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;

/**
 * Besoin d'un client. Le contenu est valide a chaque ecriture ; la publication controle en plus que
 * la date souhaitee est toujours dans le futur.
 */
public class Demande {

  public static final int LONGUEUR_MAX_TITRE = 120;
  public static final int LONGUEUR_MAX_DESCRIPTION = 5000;
  public static final int NOMBRE_MAX_PIECES_JOINTES = 5;

  /** Brouillons et demandes publiees : sans les brouillons, le quota serait sans effet. */
  public static final int NOMBRE_MAX_OUVERTES = 20;

  public static final String TITRE_SUPPRIME = "Demande supprimee";
  public static final String CONTENU_SUPPRIME = "Contenu supprime a la demande de son auteur.";

  private final Long id;
  private final Long clientId;
  private ContenuDemande contenu;
  private StatutDemande statut;
  private final Instant creeLe;
  private Instant modifieLe;
  private Instant masqueeLe;
  private String precisionMetier;

  /** Nouvelle demande, toujours creee en BROUILLON. */
  public Demande(
      Long clientId,
      Long specialiteId,
      LieuDemande lieu,
      String titre,
      String description,
      Long budgetMinCentimes,
      Long budgetMaxCentimes,
      NiveauUrgence urgence,
      Instant dateInterventionSouhaitee,
      Instant maintenant) {
    this(
        null,
        clientId,
        specialiteId,
        lieu,
        titre,
        description,
        budgetMinCentimes,
        budgetMaxCentimes,
        urgence,
        dateInterventionSouhaitee,
        StatutDemande.BROUILLON,
        maintenant,
        maintenant);
    exigerDateFuture(dateInterventionSouhaitee, maintenant);
  }

  /** Reconstitue une demande deja enregistree, jamais masquee. */
  public Demande(
      Long id,
      Long clientId,
      Long specialiteId,
      LieuDemande lieu,
      String titre,
      String description,
      Long budgetMinCentimes,
      Long budgetMaxCentimes,
      NiveauUrgence urgence,
      Instant dateInterventionSouhaitee,
      StatutDemande statut,
      Instant creeLe,
      Instant modifieLe) {
    this(
        id,
        clientId,
        specialiteId,
        lieu,
        titre,
        description,
        budgetMinCentimes,
        budgetMaxCentimes,
        urgence,
        dateInterventionSouhaitee,
        statut,
        creeLe,
        modifieLe,
        null);
  }

  /** Reconstitue une demande deja enregistree, avec la date de son masquage eventuel. */
  public Demande(
      Long id,
      Long clientId,
      Long specialiteId,
      LieuDemande lieu,
      String titre,
      String description,
      Long budgetMinCentimes,
      Long budgetMaxCentimes,
      NiveauUrgence urgence,
      Instant dateInterventionSouhaitee,
      StatutDemande statut,
      Instant creeLe,
      Instant modifieLe,
      Instant masqueeLe) {
    if (clientId == null) {
      throw new RegleMetierException("La demande doit etre rattachee a un client");
    }
    if (statut == null) {
      throw new RegleMetierException("Le statut de la demande est obligatoire");
    }
    this.id = id;
    this.clientId = clientId;
    this.statut = statut;
    this.creeLe = creeLe;
    contenu =
        new ContenuDemande(
            specialiteId,
            lieu,
            titre,
            description,
            budgetMinCentimes,
            budgetMaxCentimes,
            urgence,
            dateInterventionSouhaitee);
    this.modifieLe = modifieLe;
    this.masqueeLe = masqueeLe;
  }

  /** Seul un brouillon est modifiable : une demande publiee a deja pu recevoir des offres. */
  public void modifier(
      Long specialiteId,
      LieuDemande lieu,
      String titre,
      String description,
      Long budgetMinCentimes,
      Long budgetMaxCentimes,
      NiveauUrgence urgence,
      Instant dateInterventionSouhaitee,
      Instant maintenant) {
    exigerStatut(StatutDemande.BROUILLON, "Seule une demande en brouillon peut etre modifiee");
    exigerDateFuture(dateInterventionSouhaitee, maintenant);
    contenu =
        new ContenuDemande(
            specialiteId,
            lieu,
            titre,
            description,
            budgetMinCentimes,
            budgetMaxCentimes,
            urgence,
            dateInterventionSouhaitee);
    modifieLe = maintenant;
  }

  /**
   * La date souhaitee a pu passer depuis la creation du brouillon : elle est controlee a nouveau.
   */
  public void publier(Instant maintenant) {
    exigerStatut(StatutDemande.BROUILLON, "Seule une demande en brouillon peut etre publiee");
    exigerDateFuture(contenu.dateInterventionSouhaitee(), maintenant);
    changerStatut(StatutDemande.PUBLIEE, maintenant);
  }

  /** Les offres en attente d'une demande publiee sont refusees par le service, pas ici. */
  public void annuler(Instant maintenant) {
    if (statut != StatutDemande.BROUILLON && statut != StatutDemande.PUBLIEE) {
      throw new RegleMetierException("Seule une demande en brouillon ou publiee peut etre annulee");
    }
    changerStatut(StatutDemande.ANNULEE, maintenant);
  }

  /**
   * Une demande publiee expire quand la date souhaitee est passee, ou quand elle n'a pas change
   * depuis la date donnee : personne n'y repond plus.
   */
  public boolean estAExpirer(Instant maintenant, Instant inchangeeDepuis) {
    if (statut != StatutDemande.PUBLIEE) {
      return false;
    }
    return contenu.dateInterventionSouhaitee().isBefore(maintenant)
        || modifieLe.isBefore(inchangeeDepuis);
  }

  /** Appele a l'acceptation d'une offre, dans la meme transaction. */
  public void attribuer(Instant maintenant) {
    exigerStatut(StatutDemande.PUBLIEE, "Seule une demande publiee peut etre attribuee");
    exigerVisible();
    changerStatut(StatutDemande.ATTRIBUEE, maintenant);
  }

  /** Appele quand la mission est terminee, dans la meme transaction. */
  public void terminer(Instant maintenant) {
    exigerStatut(StatutDemande.ATTRIBUEE, "Seule une demande attribuee peut etre terminee");
    changerStatut(StatutDemande.TERMINEE, maintenant);
  }

  /** Reserve a l'annulation de la mission : le client ne peut pas annuler ici directement. */
  public void annulerAttribution(Instant maintenant) {
    exigerStatut(StatutDemande.ATTRIBUEE, "Seule une demande attribuee peut perdre son artisan");
    changerStatut(StatutDemande.ANNULEE, maintenant);
  }

  /**
   * Suppression du compte du client : le texte libre disparait, le reste (statut, lieu sans rue,
   * budget) reste pour l'historique de l'artisan. Une demande encore ouverte doit etre annulee
   * avant.
   */
  public void anonymiser(Instant maintenant) {
    if (statut == StatutDemande.BROUILLON || statut == StatutDemande.PUBLIEE) {
      throw new RegleMetierException(
          "Une demande ouverte doit etre annulee avant d'etre anonymisee");
    }
    contenu = contenu.avecTextes(TITRE_SUPPRIME, CONTENU_SUPPRIME);
    precisionMetier = null;
    modifieLe = maintenant;
  }

  /** Texte du client pour le metier Autre, deja verifie par Specialite.verifierPrecision. */
  public void preciserMetier(String precision) {
    precisionMetier = precision;
  }

  public boolean peutRecevoirOffre() {
    return statut == StatutDemande.PUBLIEE && !estMasquee();
  }

  /**
   * Moderation : une demande publiee masquee disparait pour les artisans et ne recoit plus d'offre
   * ; son client la voit toujours, signalee comme masquee.
   */
  public void masquer(Instant maintenant) {
    exigerStatut(StatutDemande.PUBLIEE, "Seule une demande publiee peut etre masquee");
    exigerVisible();
    masqueeLe = maintenant;
    modifieLe = maintenant;
  }

  public void demasquer(Instant maintenant) {
    if (!estMasquee()) {
      throw new RegleMetierException("Cette demande n'est pas masquee");
    }
    masqueeLe = null;
    modifieLe = maintenant;
  }

  public boolean estMasquee() {
    return masqueeLe != null;
  }

  private void exigerVisible() {
    if (estMasquee()) {
      throw new RegleMetierException("Cette demande est masquee par la moderation");
    }
  }

  public boolean appartientA(Long utilisateurId) {
    return clientId.equals(utilisateurId);
  }

  public static void verifierQuota(long nombreOuvertes) {
    if (nombreOuvertes >= NOMBRE_MAX_OUVERTES) {
      throw new QuotaAtteintException(
          "Vous avez déjà "
              + NOMBRE_MAX_OUVERTES
              + " demandes ouvertes : annulez-en une avant d'en créer une autre");
    }
  }

  public void verifierAjoutPieceJointe(int nombreActuel) {
    verifierModificationPiecesJointes();
    if (nombreActuel >= NOMBRE_MAX_PIECES_JOINTES) {
      throw new RegleMetierException(
          "Une demande ne peut pas avoir plus de " + NOMBRE_MAX_PIECES_JOINTES + " pieces jointes");
    }
  }

  /** Les pieces jointes font partie du contenu : elles ne changent qu'en brouillon. */
  public void verifierModificationPiecesJointes() {
    exigerStatut(
        StatutDemande.BROUILLON, "Les pieces jointes ne changent que sur une demande en brouillon");
  }

  private static void exigerDateFuture(Instant date, Instant maintenant) {
    if (date != null && !date.isAfter(maintenant)) {
      throw new RegleMetierException("La date d'intervention souhaitee doit etre dans le futur");
    }
  }

  private void exigerStatut(StatutDemande attendu, String message) {
    if (statut != attendu) {
      throw new RegleMetierException(message);
    }
  }

  private void changerStatut(StatutDemande nouveauStatut, Instant maintenant) {
    statut = nouveauStatut;
    modifieLe = maintenant;
  }

  public Long getId() {
    return id;
  }

  public Long getClientId() {
    return clientId;
  }

  public Long getSpecialiteId() {
    return contenu.specialiteId();
  }

  public Long getAdresseId() {
    return contenu.lieu().adresseId();
  }

  /** Copie faite a la creation : l'artisan voit la ville sans jamais lire l'adresse complete. */
  public String getVille() {
    return contenu.lieu().ville();
  }

  public String getCodePostal() {
    return contenu.lieu().codePostal();
  }

  public String getTitre() {
    return contenu.titre();
  }

  public String getDescription() {
    return contenu.description();
  }

  public Long getBudgetMinCentimes() {
    return contenu.budgetMinCentimes();
  }

  public Long getBudgetMaxCentimes() {
    return contenu.budgetMaxCentimes();
  }

  public NiveauUrgence getUrgence() {
    return contenu.urgence();
  }

  public Instant getDateInterventionSouhaitee() {
    return contenu.dateInterventionSouhaitee();
  }

  public StatutDemande getStatut() {
    return statut;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getModifieLe() {
    return modifieLe;
  }

  public String getPrecisionMetier() {
    return precisionMetier;
  }

  public Instant getMasqueeLe() {
    return masqueeLe;
  }
}
