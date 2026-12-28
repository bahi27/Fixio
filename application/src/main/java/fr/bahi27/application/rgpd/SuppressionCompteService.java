package fr.bahi27.application.rgpd;

import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.request.FileStorage;
import fr.bahi27.domain.user.Adresse;
import fr.bahi27.domain.user.AdresseRepository;
import fr.bahi27.domain.user.JetonCourrielRepository;
import fr.bahi27.domain.user.JetonRepository;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.PhotoProfil;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Suppression du compte (RGPD), en une seule transaction : refusee tant qu'une mission est
 * planifiee ou en cours ; sinon les donnees personnelles sont effacees ou anonymisees et
 * l'historique (statuts, prix, villes) reste pour l'autre partie. Les fichiers sont effaces apres.
 */
public class SuppressionCompteService {

  public static final String MOT_DE_PASSE_INCORRECT = "Mot de passe incorrect";

  private final UtilisateurRepository utilisateurRepository;
  private final PasswordHasher passwordHasher;
  private final ComptesEtJetons comptes;
  private final NettoyageMissions missions;
  private final NettoyageDemandesClient demandes;
  private final NettoyageProfilArtisan profils;
  private final EchangesPersonnels echanges;
  private final FichiersSupprimes fichiers;
  private final Audit audit;
  private final Transaction transaction;

  public SuppressionCompteService(
      UtilisateurRepository utilisateurRepository,
      PasswordHasher passwordHasher,
      ComptesEtJetons comptes,
      NettoyageMissions missions,
      NettoyageDemandesClient demandes,
      NettoyageProfilArtisan profils,
      EchangesPersonnels echanges,
      FichiersSupprimes fichiers,
      Audit audit,
      Transaction transaction) {
    this.utilisateurRepository = utilisateurRepository;
    this.passwordHasher = passwordHasher;
    this.comptes = comptes;
    this.missions = missions;
    this.demandes = demandes;
    this.profils = profils;
    this.echanges = echanges;
    this.fichiers = fichiers;
    this.audit = audit;
    this.transaction = transaction;
  }

  public void supprimer(Acteur titulaire, String motDePasse) {
    verifierMotDePasse(titulaire.utilisateurId(), motDePasse);
    String empreinteInutilisable = passwordHasher.hacher(UUID.randomUUID().toString());
    Cles cles = transaction.executer(() -> anonymiser(titulaire, empreinteInutilisable));
    fichiers.effacer(cles.photos(), cles.documents(), cles.photoProfil());
  }

  private void verifierMotDePasse(Long utilisateurId, String motDePasse) {
    Utilisateur utilisateur = trouver(utilisateurId);
    if (motDePasse == null
        || !passwordHasher.correspond(motDePasse, utilisateur.getMotDePasseHash())) {
      throw new RegleMetierException(MOT_DE_PASSE_INCORRECT);
    }
  }

  private Cles anonymiser(Acteur titulaire, String empreinteInutilisable) {
    Long id = titulaire.utilisateurId();
    Instant maintenant = Instant.now();
    List<Mission> sesMissions = missions.verifierAucuneEnCours(id);
    List<String> photos = demandes.anonymiser(id, maintenant);
    List<String> documents = profils.anonymiser(id, maintenant);
    missions.anonymiser(sesMissions, maintenant);
    echanges.anonymiser(id);
    Utilisateur compte = trouver(id);
    List<String> photoProfil = compte.getPhoto().map(PhotoProfil::cleStockage).stream().toList();
    comptes.anonymiser(compte, empreinteInutilisable, maintenant);
    audit.enregistrer(
        EvenementAudit.nouveau(titulaire, ActionAudit.COMPTE_SUPPRIME, id, null, maintenant));
    return new Cles(photos, documents, photoProfil);
  }

  private Utilisateur trouver(Long utilisateurId) {
    return utilisateurRepository
        .trouverParId(utilisateurId)
        .orElseThrow(() -> new RessourceIntrouvableException("Utilisateur introuvable"));
  }

  private record Cles(List<String> photos, List<String> documents, List<String> photoProfil) {}

  /** Compte, adresses et jetons du titulaire. */
  public static class ComptesEtJetons {

    private final UtilisateurRepository utilisateurRepository;
    private final AdresseRepository adresseRepository;
    private final JetonRepository jetonRepository;
    private final JetonCourrielRepository jetonCourrielRepository;

    public ComptesEtJetons(
        UtilisateurRepository utilisateurRepository,
        AdresseRepository adresseRepository,
        JetonRepository jetonRepository,
        JetonCourrielRepository jetonCourrielRepository) {
      this.utilisateurRepository = utilisateurRepository;
      this.adresseRepository = adresseRepository;
      this.jetonRepository = jetonRepository;
      this.jetonCourrielRepository = jetonCourrielRepository;
    }

    void anonymiser(Utilisateur utilisateur, String empreinteInutilisable, Instant maintenant) {
      for (Adresse adresse : adresseRepository.trouverToutesParUtilisateur(utilisateur.getId())) {
        adresse.anonymiser(maintenant);
        adresseRepository.sauvegarder(adresse);
      }
      utilisateur.anonymiser(empreinteInutilisable, maintenant);
      utilisateurRepository.sauvegarder(utilisateur);
      jetonRepository.supprimerTousPourUtilisateur(utilisateur.getId());
      jetonCourrielRepository.supprimerPourUtilisateur(utilisateur.getId());
    }
  }

  /** Efface les fichiers apres la transaction : un echec laisse un orphelin, jamais une ligne. */
  public static class FichiersSupprimes {

    private final FileStorage photos;
    private final FileStorage documents;
    private final FileStorage photosProfil;

    public FichiersSupprimes(FileStorage photos, FileStorage documents, FileStorage photosProfil) {
      this.photos = photos;
      this.documents = documents;
      this.photosProfil = photosProfil;
    }

    void effacer(
        List<String> clesPhotos, List<String> clesDocuments, List<String> clesPhotosProfil) {
      clesPhotos.forEach(photos::supprimer);
      clesDocuments.forEach(documents::supprimer);
      clesPhotosProfil.forEach(photosProfil::supprimer);
    }
  }
}
