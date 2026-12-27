package fr.bahi27.application.catalog;

import fr.bahi27.domain.catalog.CategorieMetier;
import fr.bahi27.domain.catalog.CategorieMetierRepository;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.catalog.SpecialiteRepository;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;

/** Lecture du catalogue : categories et specialites consultables par tous. */
public class CatalogueService {

  private final CategorieMetierRepository categorieRepository;
  private final SpecialiteRepository specialiteRepository;
  private final Transaction transaction;

  public CatalogueService(
      CategorieMetierRepository categorieRepository,
      SpecialiteRepository specialiteRepository,
      Transaction transaction) {
    this.categorieRepository = categorieRepository;
    this.specialiteRepository = specialiteRepository;
    this.transaction = transaction;
  }

  public PageResultat<CategorieMetier> listerCategories(PageRequete page) {
    return categorieRepository.trouverTous(page);
  }

  /** Sans categorie demandee, toutes les specialites sont listees. */
  public PageResultat<Specialite> listerSpecialites(Long categorieId, PageRequete page) {
    if (categorieId == null) {
      return specialiteRepository.trouverTous(page);
    }
    return specialiteRepository.trouverParCategorie(categorieId, page);
  }

  /** Une categorie arrive avec son metier general : c'est lui que client et artisan choisissent. */
  public CategorieMetier creerCategorie(String nom, String description) {
    CategorieMetier categorie = new CategorieMetier(nom, description);
    verifierNomDeCategorieDisponible(categorie.getNom(), null);
    return transaction.executer(
        () -> {
          CategorieMetier creee = categorieRepository.sauvegarder(categorie);
          specialiteRepository.sauvegarder(Specialite.generaleDe(creee));
          return creee;
        });
  }

  public CategorieMetier modifierCategorie(Long id, String nom, String description) {
    CategorieMetier categorie = trouverCategorie(id);
    CategorieMetier candidate = new CategorieMetier(nom, description);
    verifierNomDeCategorieDisponible(candidate.getNom(), id);
    categorie.modifier(nom, description);
    return categorieRepository.sauvegarder(categorie);
  }

  /** La categorie vient du corps de la requete : une reference invalide est une erreur 400. */
  public Specialite creerSpecialite(Long categorieId, String nom, String description) {
    if (categorieRepository.trouverParId(categorieId).isEmpty()) {
      throw new RegleMetierException("Categorie introuvable");
    }
    Specialite specialite = new Specialite(categorieId, nom, description);
    verifierNomDeSpecialiteDisponible(categorieId, specialite.getNom(), null);
    return specialiteRepository.sauvegarder(specialite);
  }

  public Specialite modifierSpecialite(Long id, String nom, String description) {
    Specialite specialite = trouverSpecialite(id);
    Specialite candidate = new Specialite(specialite.getCategorieId(), nom, description);
    verifierNomDeSpecialiteDisponible(specialite.getCategorieId(), candidate.getNom(), id);
    specialite.modifier(nom, description);
    return specialiteRepository.sauvegarder(specialite);
  }

  /**
   * Utilise par les autres modules (demandes) : la specialite vient du corps de la requete, une
   * reference invalide est une erreur 400.
   */
  public void verifierSpecialiteExiste(Long specialiteId) {
    trouverSpecialiteCitee(specialiteId);
  }

  /** La precision a enregistrer avec ce metier : nulle, sauf pour Autre ou elle est exigee. */
  public String verifierPrecision(Long specialiteId, String precision) {
    return trouverSpecialiteCitee(specialiteId).verifierPrecision(precision);
  }

  /** Reference du corps de la requete : absente, c'est un 400. */
  private Specialite trouverSpecialiteCitee(Long specialiteId) {
    return specialiteRepository
        .trouverParId(specialiteId)
        .orElseThrow(() -> new RegleMetierException("Specialite introuvable"));
  }

  /** Ressource designee dans l'adresse de la requete : absente, c'est un 404. */
  private CategorieMetier trouverCategorie(Long id) {
    return categorieRepository
        .trouverParId(id)
        .orElseThrow(() -> new RessourceIntrouvableException("Categorie introuvable"));
  }

  private Specialite trouverSpecialite(Long id) {
    return specialiteRepository
        .trouverParId(id)
        .orElseThrow(() -> new RessourceIntrouvableException("Specialite introuvable"));
  }

  /** Un meme nom de categorie ne doit pas exister deux fois. */
  private void verifierNomDeCategorieDisponible(String nom, Long categorieAutorisee) {
    categorieRepository
        .trouverParNom(nom)
        .filter(categorie -> !categorie.getId().equals(categorieAutorisee))
        .ifPresent(
            categorie -> {
              throw new RegleMetierException("Une categorie porte deja ce nom");
            });
  }

  /** Le nom d'une specialite est unique a l'interieur de sa categorie. */
  private void verifierNomDeSpecialiteDisponible(
      Long categorieId, String nom, Long specialiteAutorisee) {
    specialiteRepository
        .trouverParCategorieEtNom(categorieId, nom)
        .filter(specialite -> !specialite.getId().equals(specialiteAutorisee))
        .ifPresent(
            specialite -> {
              throw new RegleMetierException("Cette specialite existe deja dans cette categorie");
            });
  }
}
