package fr.bahi27.web.mission;

import fr.bahi27.application.catalog.CatalogueService;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.mission.MissionArtisanService;
import fr.bahi27.application.mission.MissionClientService;
import fr.bahi27.application.mission.MissionService;
import fr.bahi27.application.mission.ParticipationMission;
import fr.bahi27.application.mission.PhotosMissionService;
import fr.bahi27.application.mission.ReglesPaiement;
import fr.bahi27.application.request.AttributionService;
import fr.bahi27.application.request.DemandeCommand;
import fr.bahi27.application.request.DemandeService;
import fr.bahi27.application.request.OffreClientService;
import fr.bahi27.application.request.PhotosArtisansService;
import fr.bahi27.application.user.AdresseCommand;
import fr.bahi27.application.user.AdresseService;
import fr.bahi27.application.user.PhotoProfilService;
import fr.bahi27.application.user.ProfilService;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.web.common.FakeAdresseRepository;
import fr.bahi27.web.common.FakeCategorieMetierRepository;
import fr.bahi27.web.common.FakeJetonRepository;
import fr.bahi27.web.common.FakeProfilArtisanRepository;
import fr.bahi27.web.common.FakeSpecialiteRepository;
import fr.bahi27.web.common.FakeUtilisateurRepository;
import fr.bahi27.web.common.NotificationsMuettes;
import fr.bahi27.web.request.FakeDemandeRepository;
import fr.bahi27.web.request.FakeFileStorage;
import fr.bahi27.web.request.FakeOffreRepository;
import fr.bahi27.web.request.TransactionDirecte;
import java.time.Duration;
import java.time.Instant;

/** Une demande publiee, deux artisans et une offre de chacun, avec de faux depots en memoire. */
public final class ScenarioMission {

  public final FakeUtilisateurRepository utilisateurs = new FakeUtilisateurRepository();
  public final FakeProfilArtisanRepository profils = new FakeProfilArtisanRepository();
  public final FakeDemandeRepository demandes = new FakeDemandeRepository();
  public final FakeOffreRepository offres = new FakeOffreRepository();
  public final FakeMissionRepository missions = new FakeMissionRepository(this::participe);
  public final TransactionDirecte transaction = new TransactionDirecte();
  public final AdresseService adresseService = new AdresseService(new FakeAdresseRepository());
  public final ProfilArtisanService profilService;
  public final DemandeService demandeService;
  public final MissionService missionService;
  public final MissionClientService clientService;
  public final MissionArtisanService artisanService;
  public final OffreClientService offresRecues;
  public final PhotosArtisansService photosArtisans;
  public final PhotosMissionService photosMission;
  public final Utilisateur client =
      creerUtilisateur("client@exemple.fr", "Lea", "0600000001", Role.CLIENT);
  public final Utilisateur artisan =
      creerUtilisateur("artisan@exemple.fr", "Hortense", "0600000002", Role.ARTISAN);
  public final Utilisateur autreArtisan =
      creerUtilisateur("autre@exemple.fr", "Paul", "0600000003", Role.ARTISAN);
  public final Utilisateur autreClient =
      creerUtilisateur("intrus@exemple.fr", "Max", "0600000004", Role.CLIENT);
  public final Long adresseId;
  public final Long demandeId;
  public final Long offreId;
  public final Long autreOffreId;

  public ScenarioMission() {
    FakeSpecialiteRepository specialites = new FakeSpecialiteRepository();
    Long specialiteId = specialites.sauvegarder(new Specialite(1L, "Fuite", null)).getId();
    CatalogueService catalogue =
        new CatalogueService(
            new FakeCategorieMetierRepository(), specialites, new TransactionDirecte());
    profilService =
        new ProfilArtisanService(profils, specialites, numeroSiret -> ResultatAnnuaire.ACTIF);
    demandeService = new DemandeService(demandes, offres, adresseService, catalogue, transaction);
    offresRecues =
        new OffreClientService(demandeService, demandes, offres, profilService, transaction);
    missionService =
        new MissionService(
            missions,
            offresRecues,
            adresseService,
            transaction,
            NotificationsMuettes.pour(utilisateurs, profils));
    AttributionService attributionService = new AttributionService(demandes, offres);
    ProfilService comptes = new ProfilService(utilisateurs, new FakeJetonRepository());
    clientService =
        new MissionClientService(
            missions,
            attributionService,
            profilService,
            comptes,
            transaction,
            NotificationsMuettes.pour(utilisateurs, profils),
            ReglesPaiement.AUCUNE);
    artisanService =
        new MissionArtisanService(
            missions,
            attributionService,
            profilService,
            comptes,
            transaction,
            NotificationsMuettes.pour(utilisateurs, profils),
            ReglesPaiement.AUCUNE);
    PhotoProfilService photos =
        new PhotoProfilService(utilisateurs, new FakeFileStorage(), contenu -> {}, transaction);
    photosArtisans = new PhotosArtisansService(offresRecues, profils, utilisateurs, photos);
    photosMission =
        new PhotosMissionService(
            artisanService, attributionService, photosArtisans, utilisateurs, photos);
    adresseId =
        adresseService
            .ajouter(
                client.getId(),
                new AdresseCommand("12 rue des Lilas", "69001", "Lyon", "France", true))
            .getId();
    demandeId = demandeService.creer(client.getId(), commande(specialiteId)).getId();
    demandeService.publier(client.getId(), demandeId);
    offreId = proposer(artisan, "Plomberie Durand", "10000000000008", 45_000L);
    autreOffreId = proposer(autreArtisan, "Plomberie Martin", "10000000000016", 50_000L);
  }

  /** Accepte l'offre et rend l'identifiant de la mission creee. */
  public Long accepter() {
    return missionService
        .creerDepuisAcceptation(client.getId(), demandeId, offreId)
        .mission()
        .getId();
  }

  /** Participants des missions de ce scenario. */
  public ParticipationMission participation() {
    return new ParticipationMission(
        missions, new AttributionService(demandes, offres), profilService);
  }

  private boolean participe(Long idOffre, Long utilisateurId) {
    Offre offre = offres.trouverParId(idOffre).orElseThrow();
    return demandes.trouverParId(offre.getDemandeId()).orElseThrow().appartientA(utilisateurId)
        || profils
            .trouverParId(offre.getArtisanId())
            .orElseThrow()
            .getUtilisateurId()
            .equals(utilisateurId);
  }

  private Long proposer(Utilisateur auteur, String nom, String siret, Long prix) {
    Long profilId =
        profils.sauvegarder(new ProfilArtisan(auteur.getId(), nom, siret, "Lyon", null)).getId();
    Instant maintenant = Instant.now();
    return offres
        .sauvegarder(
            new Offre(
                demandeId,
                profilId,
                prix,
                null,
                2.0,
                maintenant.plus(Duration.ofDays(5)),
                maintenant))
        .getId();
  }

  private DemandeCommand commande(Long specialiteId) {
    return new DemandeCommand(
        specialiteId,
        adresseId,
        "Fuite sous evier",
        "Description",
        1L,
        2L,
        NiveauUrgence.NORMALE,
        Instant.now().plus(Duration.ofDays(3)),
        null);
  }

  private Utilisateur creerUtilisateur(String email, String prenom, String telephone, Role role) {
    return utilisateurs.sauvegarder(
        new Utilisateur(email, "hache", "Legalissime", prenom, telephone, role));
  }
}
