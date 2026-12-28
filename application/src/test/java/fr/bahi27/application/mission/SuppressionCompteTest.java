package fr.bahi27.application.mission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.audit.FakeAudit;
import fr.bahi27.application.catalog.FakeDocumentVerificationRepository;
import fr.bahi27.application.messaging.FakeMessageMissionRepository;
import fr.bahi27.application.notification.FakePreferencesNotificationRepository;
import fr.bahi27.application.request.FakeFileStorage;
import fr.bahi27.application.request.FakePieceJointeRepository;
import fr.bahi27.application.request.ImagesDeTest;
import fr.bahi27.application.review.FakeAvisRepository;
import fr.bahi27.application.rgpd.DonneesPersonnelles;
import fr.bahi27.application.rgpd.EchangesPersonnels;
import fr.bahi27.application.rgpd.ExportDonneesService;
import fr.bahi27.application.rgpd.NettoyageDemandesClient;
import fr.bahi27.application.rgpd.NettoyageMissions;
import fr.bahi27.application.rgpd.NettoyageProfilArtisan;
import fr.bahi27.application.rgpd.SuppressionCompteService;
import fr.bahi27.application.user.FakeJetonCourrielRepository;
import fr.bahi27.application.user.FakeJetonRepository;
import fr.bahi27.application.user.FakePasswordHasher;
import fr.bahi27.application.user.PhotoProfilService;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.messaging.MessageMission;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.notification.PreferencesNotification;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.FormatImage;
import fr.bahi27.domain.request.PieceJointe;
import fr.bahi27.domain.request.StatutDemande;
import fr.bahi27.domain.request.StatutOffre;
import fr.bahi27.domain.review.Avis;
import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import java.io.ByteArrayInputStream;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Suppression de compte (RGPD) et export, sur le scenario d'une demande et de deux offres. */
class SuppressionCompteTest {

  private static final String MOT_DE_PASSE = "motdepasse-solide";

  private final ScenarioMission scenario = new ScenarioMission();
  private final FakePieceJointeRepository pieces = new FakePieceJointeRepository();
  private final FakeDocumentVerificationRepository documents =
      new FakeDocumentVerificationRepository();
  private final FakeFileStorage photos = new FakeFileStorage();
  private final FakeFileStorage photosProfil = new FakeFileStorage();
  private final FakeJetonRepository sessions = new FakeJetonRepository();
  private final FakeAudit audit = new FakeAudit();
  private final FakeAvisRepository avis = new FakeAvisRepository();
  private final FakeMessageMissionRepository messages = new FakeMessageMissionRepository();
  private final FakePreferencesNotificationRepository preferences =
      new FakePreferencesNotificationRepository();
  private final EchangesPersonnels echanges =
      new EchangesPersonnels(avis, messages, scenario.notificationsEnBase, preferences);
  private SuppressionCompteService service;

  @BeforeEach
  void preparer() {
    FakePasswordHasher hasher = new FakePasswordHasher();
    for (Utilisateur u : new Utilisateur[] {scenario.client, scenario.artisan}) {
      u.changerMotDePasse(hasher.hacher(MOT_DE_PASSE));
      scenario.utilisateurs.sauvegarder(u);
    }
    service =
        new SuppressionCompteService(
            scenario.utilisateurs,
            hasher,
            new SuppressionCompteService.ComptesEtJetons(
                scenario.utilisateurs,
                scenario.adresses,
                sessions,
                new FakeJetonCourrielRepository()),
            new NettoyageMissions(scenario.missions),
            new NettoyageDemandesClient(scenario.demandes, scenario.offres, pieces),
            new NettoyageProfilArtisan(scenario.profils, scenario.offres, documents),
            echanges,
            new SuppressionCompteService.FichiersSupprimes(
                photos, new FakeFileStorage(), photosProfil),
            audit,
            scenario.transaction);
  }

  @Test
  void un_mauvais_mot_de_passe_ou_une_mission_planifiee_bloquent_tout() {
    scenario.accepter();

    RegleMetierException motDePasse =
        assertThrows(RegleMetierException.class, () -> service.supprimer(client(), "faux"));
    RegleMetierException mission =
        assertThrows(RegleMetierException.class, () -> service.supprimer(client(), MOT_DE_PASSE));

    assertEquals(SuppressionCompteService.MOT_DE_PASSE_INCORRECT, motDePasse.getMessage());
    assertEquals(NettoyageMissions.MISSION_EN_COURS, mission.getMessage());
    assertEquals(
        "client@exemple.fr", scenario.utilisateurs.retrouver(scenario.client.getId()).getEmail());
    assertTrue(audit.evenements().isEmpty());
  }

  @Test
  void le_client_supprime_annule_sa_demande_ouverte_et_efface_ses_donnees() {
    Long sessionClient = scenario.client.getId();
    sessions.sauvegarder(
        new Jeton(sessionClient, "s", Instant.now(), Instant.now().plusSeconds(60)));
    PieceJointe photo = ajouterPhoto();

    service.supprimer(client(), MOT_DE_PASSE);

    Utilisateur compte = scenario.utilisateurs.retrouver(sessionClient);
    assertEquals("compte-supprime-" + sessionClient + "@supprime.invalid", compte.getEmail());
    assertNull(compte.getTelephone());
    assertEquals(StatutUtilisateur.DESACTIVE, compte.getStatut());
    Demande demande = scenario.demandes.trouverParId(scenario.demandeId).orElseThrow();
    assertEquals(StatutDemande.ANNULEE, demande.getStatut());
    assertEquals(Demande.TITRE_SUPPRIME, demande.getTitre());
    assertEquals(
        StatutOffre.REFUSEE,
        scenario.offres.trouverParId(scenario.offreId).orElseThrow().getStatut());
    assertTrue(
        scenario.adresses.trouverToutesParUtilisateur(sessionClient).stream()
            .allMatch(a -> a.getRue().equals("Adresse supprimee") && a.estSupprimee()));
    assertTrue(pieces.trouverParId(photo.getId()).isEmpty());
    assertEquals(0, photos.nombreFichiers());
    assertTrue(sessions.trouverParEmpreinte("s").isEmpty());
    assertEquals(ActionAudit.COMPTE_SUPPRIME, audit.evenements().getFirst().action());
  }

  @Test
  void l_artisan_supprime_apres_une_mission_annulee_garde_l_historique_sans_identite() {
    Long missionId = scenario.accepter();
    Mission mission = scenario.missions.trouverParId(missionId).orElseThrow();
    mission.annuler(Instant.now());
    scenario.missions.sauvegarder(mission);

    service.supprimer(new Acteur(scenario.artisan.getId(), "203.0.113.5"), MOT_DE_PASSE);

    ProfilArtisan profil =
        scenario.profils.trouverParUtilisateur(scenario.artisan.getId()).orElseThrow();
    assertNull(profil.getNumeroSiret());
    assertEquals(ProfilArtisan.NOM_COMPTE_SUPPRIME, profil.getNomAffichage());
    assertEquals(StatutVerification.REFUSE, profil.getStatutVerification());
    Mission relue = scenario.missions.trouverParId(missionId).orElseThrow();
    assertEquals(Mission.RUE_SUPPRIMEE, relue.getAdresse().rue());
    assertEquals(45_000L, relue.getPrixFinalCentimes());
    assertEquals(
        StatutOffre.ACCEPTEE,
        scenario.offres.trouverParId(scenario.offreId).orElseThrow().getStatut());
  }

  @Test
  void l_export_contient_les_avis_les_messages_et_les_choix_d_emails() {
    echangesTermines();
    Long client = scenario.client.getId();

    EchangesPersonnels.Export exporte = export().exporter(client).echanges();

    assertEquals(1, exporte.avisDonnes().size());
    assertEquals(1, exporte.messages().size());
    assertFalse(exporte.preferences().isCourrielOffres());
    assertEquals(1, export().exporter(scenario.artisan.getId()).echanges().avisRecus().size());
  }

  @Test
  void la_suppression_efface_les_echanges_et_garde_la_note() {
    Avis donne = echangesTermines();
    Long client = scenario.client.getId();
    assertFalse(scenario.notificationsEnBase.pour(client).isEmpty());

    service.supprimer(new Acteur(client, "203.0.113.5"), MOT_DE_PASSE);

    Avis anonyme = avis.trouverParId(donne.getId()).orElseThrow();
    assertNull(anonyme.getCommentaire());
    assertEquals(5, anonyme.getNote());
    assertEquals(
        MessageMission.CONTENU_SUPPRIME, messages.trouverParAuteur(client).getFirst().getContenu());
    assertTrue(scenario.notificationsEnBase.pour(client).isEmpty());
    assertTrue(preferences.trouverParUtilisateur(client).isEmpty());
  }

  private Avis echangesTermines() {
    Long missionId = scenario.accepter();
    Long client = scenario.client.getId();
    Long artisan = scenario.artisan.getId();
    Instant maintenant = Instant.now();
    messages.sauvegarder(MessageMission.ecrire(missionId, client, "Portail bleu", maintenant));
    scenario.artisanService.planifier(artisan, missionId, maintenant.plusSeconds(86400));
    scenario.artisanService.demarrer(artisan, missionId);
    scenario.artisanService.terminer(artisan, missionId);
    Long profil = scenario.profils.trouverParUtilisateur(artisan).orElseThrow().getId();
    preferences.sauvegarder(new PreferencesNotification(client, false, true, true, maintenant));
    return avis.sauvegarder(Avis.deposer(missionId, profil, client, 5, "Merci", maintenant));
  }

  private PhotoProfilService photoProfil() {
    return new PhotoProfilService(
        scenario.utilisateurs, photosProfil, contenu -> {}, scenario.transaction);
  }

  @Test
  void la_photo_de_profil_est_exportee_puis_effacee_avec_le_compte() {
    Long id = scenario.client.getId();
    byte[] image = ImagesDeTest.png();
    photoProfil().enregistrer(id, image);
    assertTrue(export().exporter(id).photo().startsWith("data:image/png;base64,"));

    service.supprimer(client(), MOT_DE_PASSE);

    assertTrue(scenario.utilisateurs.retrouver(id).getPhoto().isEmpty());
    assertEquals(0, photosProfil.nombreFichiers());
  }

  private ExportDonneesService export() {
    return new ExportDonneesService(
        scenario.utilisateurs,
        photoProfil(),
        scenario.adresses,
        scenario.profils,
        scenario.demandes,
        scenario.offres,
        scenario.missions,
        echanges,
        scenario.transaction);
  }

  @Test
  void l_export_rend_les_donnees_du_seul_titulaire() {
    ExportDonneesService export = export();

    DonneesPersonnelles client = export.exporter(scenario.client.getId());
    DonneesPersonnelles artisan = export.exporter(scenario.artisan.getId());

    assertEquals("client@exemple.fr", client.compte().getEmail());
    assertEquals(1, client.adresses().size());
    assertEquals(1, client.demandes().size());
    assertTrue(client.offres().isEmpty() && client.profilArtisan().isEmpty());
    assertEquals(1, artisan.offres().size());
    assertTrue(artisan.demandes().isEmpty() && artisan.profilArtisan().isPresent());
  }

  private Acteur client() {
    return new Acteur(scenario.client.getId(), "203.0.113.4");
  }

  private PieceJointe ajouterPhoto() {
    PieceJointe piece =
        pieces.sauvegarder(
            new PieceJointe(scenario.demandeId, "photo.png", FormatImage.PNG, 3, Instant.now()));
    photos.sauvegarder(
        piece.getCleStockage(), new ByteArrayInputStream(new byte[] {1, 2, 3}), "image/png");
    return piece;
  }
}
