package fr.bahi27.application.catalog;

import fr.bahi27.domain.catalog.ArtisanSpecialite;
import fr.bahi27.domain.catalog.MoyenPaiement;
import fr.bahi27.domain.catalog.NumeroSiret;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.catalog.SpecialiteRepository;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.catalog.TexteProfilArtisan;
import fr.bahi27.domain.catalog.VerificationEntreprise;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** Cycle de vie du profil artisan : creation, mise a jour, specialites et verification. */
public class ProfilArtisanService {

  private static final String PROFIL_INTROUVABLE = "Profil artisan introuvable";

  private final ProfilArtisanRepository profilRepository;
  private final SpecialiteRepository specialiteRepository;
  private final VerificationEntreprise verificationEntreprise;

  public ProfilArtisanService(
      ProfilArtisanRepository profilRepository,
      SpecialiteRepository specialiteRepository,
      VerificationEntreprise verificationEntreprise) {
    this.profilRepository = profilRepository;
    this.specialiteRepository = specialiteRepository;
    this.verificationEntreprise = verificationEntreprise;
  }

  public ProfilArtisan creer(Long utilisateurId, CreationProfilCommand commande) {
    if (profilRepository.trouverParUtilisateur(utilisateurId).isPresent()) {
      throw new RegleMetierException("Cet utilisateur a deja un profil artisan");
    }
    String siret = NumeroSiret.valider(commande.numeroSiret());
    verifierSiretDisponible(siret, null);
    ProfilArtisan profil =
        new ProfilArtisan(
            utilisateurId,
            commande.nomAffichage(),
            siret,
            commande.villeIntervention(),
            commande.description());
    profil.noterResultatAnnuaire(verificationEntreprise.verifier(siret));
    return profilRepository.sauvegarder(profil);
  }

  /** Refuse un SIRET deja inscrit et le metier Autre, que seul l'artisan peut preciser. */
  public ResultatAnnuaire controlerAvantInvitation(String siret, Long specialiteId) {
    verifierSiretDisponible(siret, null);
    if (trouverSpecialiteCitee(specialiteId).estAutre()) {
      throw new RegleMetierException("Choisissez un metier de la liste, autre que Autre");
    }
    return verificationEntreprise.verifier(siret);
  }

  /** Utilise par les demandes et les offres : un artisan sans profil n'est habilite a rien. */
  public HabilitationArtisan consulterHabilitation(Long utilisateurId) {
    return profilRepository
        .trouverParUtilisateur(utilisateurId)
        .map(this::versHabilitation)
        .orElse(HabilitationArtisan.sansProfil());
  }

  public ArtisanRetenu consulterRetenu(Long profilId) {
    ProfilArtisan profil = consulterParId(profilId);
    return new ArtisanRetenu(
        profil.getUtilisateurId(), profil.getNomAffichage(), profil.getMoyensPaiement());
  }

  /** Profils publics des artisans d'une page d'offres, avec leur tarif pour la specialite. */
  public List<ArtisanPublic> consulterArtisansPublics(List<Long> profilIds, Long specialiteId) {
    List<ArtisanPublic> artisans = new ArrayList<>();
    for (ProfilArtisan profil : profilRepository.trouverParIds(profilIds)) {
      artisans.add(
          new ArtisanPublic(
              profil.getId(),
              profil.getNomAffichage(),
              profil.getNoteMoyenne(),
              profil.getNombreAvis(),
              tarifPour(profil, specialiteId),
              profil.getVilleIntervention(),
              profil.getMoyensPaiement()));
    }
    return artisans;
  }

  private static Long tarifPour(ProfilArtisan profil, Long specialiteId) {
    for (ArtisanSpecialite specialite : profil.getSpecialites()) {
      if (specialite.getSpecialiteId().equals(specialiteId)) {
        return specialite.getTarifHoraireIndicatifCentimes();
      }
    }
    return null;
  }

  private HabilitationArtisan versHabilitation(ProfilArtisan profil) {
    return new HabilitationArtisan(
        profil.getId(),
        profil.estVerifie(),
        metiersVisibles(profil),
        CommunesDeFrance.codesPostauxTropLoin(profil.getVilleIntervention()),
        !profil.getMoyensPaiement().isEmpty());
  }

  /**
   * LA regle des metiers, ecrite ici seulement : un artisan voit les demandes de tous les metiers
   * des categories qu'il a choisies, generaux ou precis, plus le metier Autre, que tous voient.
   * Sans aucun metier choisi, il ne voit rien. Elle vaut pour la liste des demandes, l'acces a leur
   * detail et l'envoi d'une offre (HabilitationArtisan).
   */
  private List<Long> metiersVisibles(ProfilArtisan profil) {
    List<Long> siens =
        profil.getSpecialites().stream().map(ArtisanSpecialite::getSpecialiteId).toList();
    if (siens.isEmpty()) {
      return List.of();
    }
    List<Long> categories =
        specialiteRepository.trouverParIds(siens).stream()
            .map(Specialite::getCategorieId)
            .distinct()
            .toList();
    Stream<Specialite> autre =
        specialiteRepository.trouverParNom(Specialite.AUTRE).filter(Specialite::estAutre).stream();
    return Stream.concat(specialiteRepository.trouverParCategories(categories).stream(), autre)
        .map(Specialite::getId)
        .distinct()
        .toList();
  }

  /** Comptes des artisans verifies et disponibles qui voient ce metier, a moins de 100 km. */
  public List<Long> artisansAPrevenir(Long specialiteId, String codePostal) {
    return profilRepository.trouverDisponibles().stream()
        .filter(profil -> metiersVisibles(profil).contains(specialiteId))
        .filter(
            profil ->
                !CommunesDeFrance.codesPostauxTropLoin(profil.getVilleIntervention())
                    .contains(codePostal))
        .map(ProfilArtisan::getUtilisateurId)
        .toList();
  }

  public ProfilArtisan consulter(Long utilisateurId) {
    return profilRepository
        .trouverParUtilisateur(utilisateurId)
        .orElseThrow(() -> new RessourceIntrouvableException(PROFIL_INTROUVABLE));
  }

  /** ADMIN : metiers choisis par ce compte ; vide sans profil artisan. */
  public List<ArtisanSpecialite> metiersDuCompte(Long utilisateurId) {
    return profilRepository
        .trouverParUtilisateur(utilisateurId)
        .map(ProfilArtisan::getSpecialites)
        .orElse(List.of());
  }

  public ProfilArtisan modifier(Long utilisateurId, ModificationProfilCommand commande) {
    ProfilArtisan profil = consulter(utilisateurId);
    profil.changerNomAffichage(commande.nomAffichage());
    profil.changerVilleIntervention(commande.villeIntervention());
    profil.modifierDescription(commande.description());
    profil.definirDisponibilite(commande.disponible());
    return profilRepository.sauvegarder(profil);
  }

  /** Comment le client peut payer l'artisan, directement : virement, carte, especes, cheque. */
  public ProfilArtisan choisirMoyensPaiement(Long utilisateurId, List<MoyenPaiement> moyens) {
    ProfilArtisan profil = consulter(utilisateurId);
    profil.choisirMoyensPaiement(moyens);
    return profilRepository.sauvegarder(profil);
  }

  /** Un profil verifie qui change de SIRET repasse en attente de verification. */
  public ProfilArtisan changerSiret(Long utilisateurId, String numeroSiret) {
    ProfilArtisan profil = consulter(utilisateurId);
    String siret = NumeroSiret.valider(numeroSiret);
    verifierSiretDisponible(siret, profil.getId());
    profil.noterResultatAnnuaire(verificationEntreprise.verifier(siret));
    profil.changerSiret(siret);
    return profilRepository.sauvegarder(profil);
  }

  /** Remplace la liste des specialites du profil par celle fournie. */
  public ProfilArtisan definirSpecialites(
      Long utilisateurId, List<SpecialiteArtisanCommand> commandes) {
    ProfilArtisan profil = consulter(utilisateurId);
    verifierAbsenceDeDoublon(commandes);
    commandes.forEach(commande -> trouverSpecialiteCitee(commande.specialiteId()));
    retirerSpecialitesAbsentes(profil, commandes);
    for (SpecialiteArtisanCommand commande : commandes) {
      appliquerSpecialite(profil, commande);
    }
    return profilRepository.sauvegarder(profil);
  }

  /** ADMIN : un profil, quel que soit son statut. */
  public ProfilArtisan consulterParId(Long profilId) {
    return profilRepository
        .trouverParId(profilId)
        .orElseThrow(() -> new RessourceIntrouvableException(PROFIL_INTROUVABLE));
  }

  /** ADMIN : file des profils a verifier, ou deja traites. */
  public PageResultat<ProfilArtisan> listerParStatut(StatutVerification statut, PageRequete page) {
    return profilRepository.trouverParStatut(statut, page);
  }

  /** Recherche publique des artisans verifies par specialite et ville, toujours paginee. */
  public PageResultat<ArtisanTrouve> rechercherArtisans(
      Long specialiteId, String ville, PageRequete page) {
    if (specialiteId == null) {
      throw new RegleMetierException("La specialite recherchee est obligatoire");
    }
    String villeNormalisee = TexteProfilArtisan.normaliserVille(ville);
    PageResultat<ProfilArtisan> profils =
        profilRepository.rechercher(specialiteId, villeNormalisee, page);
    Map<Long, String> nomsSpecialites = nomsDesSpecialites(profils.elements());
    List<ArtisanTrouve> trouves =
        profils.elements().stream()
            .map(profil -> versArtisanTrouve(profil, nomsSpecialites))
            .toList();
    return new PageResultat<>(trouves, profils.total());
  }

  private Map<Long, String> nomsDesSpecialites(List<ProfilArtisan> profils) {
    List<Long> ids =
        profils.stream()
            .flatMap(profil -> profil.getSpecialites().stream())
            .map(ArtisanSpecialite::getSpecialiteId)
            .distinct()
            .toList();
    Map<Long, String> noms = new HashMap<>();
    for (Specialite specialite : specialiteRepository.trouverParIds(ids)) {
      noms.put(specialite.getId(), specialite.getNom());
    }
    return noms;
  }

  /** Un artisan qui a choisi Autre est presente par son vrai metier, qu'il a precise. */
  private static String nomAffiche(ArtisanSpecialite specialite, Map<Long, String> noms) {
    String precision = specialite.getPrecisionMetier();
    return precision != null ? precision : noms.get(specialite.getSpecialiteId());
  }

  private static ArtisanTrouve versArtisanTrouve(ProfilArtisan profil, Map<Long, String> noms) {
    List<ArtisanTrouve.SpecialiteTrouvee> specialites =
        profil.getSpecialites().stream()
            .map(
                specialite ->
                    new ArtisanTrouve.SpecialiteTrouvee(
                        specialite.getSpecialiteId(),
                        nomAffiche(specialite, noms),
                        specialite.getTarifHoraireIndicatifCentimes(),
                        specialite.getAnneesExperience()))
            .toList();
    return new ArtisanTrouve(
        profil.getId(),
        profil.getNomAffichage(),
        profil.getVilleIntervention(),
        profil.getDescription(),
        profil.getNoteMoyenne(),
        profil.getNombreAvis(),
        specialites);
  }

  private void appliquerSpecialite(ProfilArtisan profil, SpecialiteArtisanCommand commande) {
    ajouterOuModifier(profil, commande);
    Specialite specialite = trouverSpecialiteCitee(commande.specialiteId());
    profil.preciserMetier(
        commande.specialiteId(), specialite.verifierPrecision(commande.precisionMetier()));
  }

  private void ajouterOuModifier(ProfilArtisan profil, SpecialiteArtisanCommand commande) {
    if (profilPossede(profil, commande.specialiteId())) {
      profil.modifierSpecialite(
          commande.specialiteId(),
          commande.tarifHoraireIndicatifCentimes(),
          commande.anneesExperience());
    } else {
      profil.ajouterSpecialite(
          commande.specialiteId(),
          commande.tarifHoraireIndicatifCentimes(),
          commande.anneesExperience());
    }
  }

  private void retirerSpecialitesAbsentes(
      ProfilArtisan profil, List<SpecialiteArtisanCommand> commandes) {
    for (var existante : profil.getSpecialites()) {
      boolean conservee =
          commandes.stream()
              .anyMatch(commande -> commande.specialiteId().equals(existante.getSpecialiteId()));
      if (!conservee) {
        profil.retirerSpecialite(existante.getSpecialiteId());
      }
    }
  }

  private static boolean profilPossede(ProfilArtisan profil, Long specialiteId) {
    return profil.getSpecialites().stream()
        .anyMatch(specialite -> specialite.getSpecialiteId().equals(specialiteId));
  }

  private static void verifierAbsenceDeDoublon(List<SpecialiteArtisanCommand> commandes) {
    Set<Long> vus = new HashSet<>();
    for (SpecialiteArtisanCommand commande : commandes) {
      if (!vus.add(commande.specialiteId())) {
        throw new RegleMetierException("Une specialite est presente deux fois dans la liste");
      }
    }
  }

  private Specialite trouverSpecialiteCitee(Long specialiteId) {
    return specialiteRepository
        .trouverParId(specialiteId)
        .orElseThrow(() -> new RegleMetierException("Specialite introuvable"));
  }

  private void verifierSiretDisponible(String siret, Long profilAutorise) {
    profilRepository
        .trouverParSiret(siret)
        .filter(profil -> !profil.getId().equals(profilAutorise))
        .ifPresent(
            profil -> {
              throw new RegleMetierException("Ce numero SIRET est deja utilise");
            });
  }
}
