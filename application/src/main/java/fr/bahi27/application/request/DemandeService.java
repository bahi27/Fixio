package fr.bahi27.application.request;

import fr.bahi27.application.catalog.CatalogueService;
import fr.bahi27.application.user.AdresseService;
import fr.bahi27.application.user.LieuIntervention;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.DemandeRepository;
import fr.bahi27.domain.request.FiltreDemandes;
import fr.bahi27.domain.request.LieuDemande;
import fr.bahi27.domain.request.OffreRepository;
import fr.bahi27.domain.request.StatutDemande;
import java.time.Instant;

/** Demandes du client connecte : il ne voit et ne modifie que les siennes. */
public class DemandeService {

  private final DemandeRepository demandeRepository;
  private final OffreRepository offreRepository;
  private final AdresseService adresseService;
  private final CatalogueService catalogueService;
  private final Transaction transaction;

  public DemandeService(
      DemandeRepository demandeRepository,
      OffreRepository offreRepository,
      AdresseService adresseService,
      CatalogueService catalogueService,
      Transaction transaction) {
    this.demandeRepository = demandeRepository;
    this.offreRepository = offreRepository;
    this.adresseService = adresseService;
    this.catalogueService = catalogueService;
    this.transaction = transaction;
  }

  public Demande creer(Long clientId, DemandeCommand commande) {
    LieuDemande lieu = verifierReferences(clientId, commande);
    Demande.verifierQuota(demandeRepository.compterOuvertes(clientId));
    Demande demande =
        new Demande(
            clientId,
            commande.specialiteId(),
            lieu,
            commande.titre(),
            commande.description(),
            commande.budgetMinCentimes(),
            commande.budgetMaxCentimes(),
            commande.urgence(),
            commande.dateInterventionSouhaitee(),
            Instant.now());
    demande.preciserMetier(precisionDe(commande));
    return demandeRepository.sauvegarder(demande);
  }

  public Demande modifier(Long clientId, Long demandeId, DemandeCommand commande) {
    return transaction.executer(
        () -> {
          Demande demande = trouverSienne(clientId, demandeId);
          LieuDemande lieu = verifierReferences(clientId, commande);
          demande.modifier(
              commande.specialiteId(),
              lieu,
              commande.titre(),
              commande.description(),
              commande.budgetMinCentimes(),
              commande.budgetMaxCentimes(),
              commande.urgence(),
              commande.dateInterventionSouhaitee(),
              Instant.now());
          demande.preciserMetier(precisionDe(commande));
          return demandeRepository.sauvegarder(demande);
        });
  }

  /** La specialite et l'adresse ont pu disparaitre depuis la creation du brouillon. */
  public Demande publier(Long clientId, Long demandeId) {
    return transaction.executer(
        () -> {
          Demande demande = trouverSienne(clientId, demandeId);
          catalogueService.verifierSpecialiteExiste(demande.getSpecialiteId());
          adresseService.trouverLieuIntervention(clientId, demande.getAdresseId());
          demande.publier(Instant.now());
          return demandeRepository.sauvegarder(demande);
        });
  }

  /** Annuler une demande publiee refuse dans la meme transaction ses offres en attente. */
  public Demande annuler(Long clientId, Long demandeId) {
    return transaction.executer(
        () -> {
          Demande demande = trouverSienne(clientId, demandeId);
          boolean etaitPubliee = demande.getStatut() == StatutDemande.PUBLIEE;
          Instant maintenant = Instant.now();
          demande.annuler(maintenant);
          Demande annulee = demandeRepository.sauvegarder(demande);
          if (etaitPubliee) {
            refuserOffresEnAttente(demandeId, maintenant);
          }
          return annulee;
        });
  }

  /** statut nul : toutes ses demandes. */
  public PageResultat<Demande> listerSiennes(
      Long clientId, StatutDemande statut, PageRequete page) {
    return demandeRepository.rechercher(new FiltreDemandes(statut, null, clientId, null), page);
  }

  public Demande consulterSienne(Long clientId, Long demandeId) {
    return trouverSienne(clientId, demandeId);
  }

  /** Demande absente ou d'un autre client : meme reponse, son existence n'est pas revelee. */
  Demande trouverSienne(Long clientId, Long demandeId) {
    return demandeRepository
        .trouverParId(demandeId)
        .filter(demande -> demande.appartientA(clientId))
        .orElseThrow(() -> new RessourceIntrouvableException("Demande introuvable"));
  }

  private LieuDemande verifierReferences(Long clientId, DemandeCommand commande) {
    catalogueService.verifierSpecialiteExiste(commande.specialiteId());
    LieuIntervention lieu = adresseService.trouverLieuIntervention(clientId, commande.adresseId());
    return new LieuDemande(lieu.adresseId(), lieu.codePostal(), lieu.ville());
  }

  private String precisionDe(DemandeCommand commande) {
    return catalogueService.verifierPrecision(commande.specialiteId(), commande.precisionMetier());
  }

  private void refuserOffresEnAttente(Long demandeId, Instant maintenant) {
    OffresEnAttente.refuser(offreRepository, demandeId, maintenant);
  }
}
