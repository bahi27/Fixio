package fr.bahi27.web.request;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.application.catalog.CatalogueService;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.request.DemandeArtisanService;
import fr.bahi27.application.request.DemandeCommand;
import fr.bahi27.application.request.DemandeService;
import fr.bahi27.application.request.OffreArtisanService;
import fr.bahi27.application.request.OffreClientService;
import fr.bahi27.application.request.PhotosArtisansService;
import fr.bahi27.application.request.PieceJointeService;
import fr.bahi27.application.user.AdresseService;
import fr.bahi27.domain.catalog.MoyenPaiement;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.common.AccesInterditException;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.StatutDemande;
import fr.bahi27.domain.request.StatutOffre;
import fr.bahi27.domain.user.Adresse;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.web.common.FakeAdresseRepository;
import fr.bahi27.web.common.FakeCategorieMetierRepository;
import fr.bahi27.web.common.FakeProfilArtisanRepository;
import fr.bahi27.web.common.FakeSpecialiteRepository;
import fr.bahi27.web.common.FakeUtilisateurRepository;
import fr.bahi27.web.common.NotificationsMuettes;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.UtilisateurCourant;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

/** Controllers vus par l'artisan et offres recues par le client, avec de faux repositories. */
class ArtisanControllersTest {

  private DemandeArtisanController demandeArtisanController;
  private OffreArtisanController offreArtisanController;
  private OffreClientController offreClientController;
  private MockHttpServletRequest requeteClient;
  private MockHttpServletRequest requeteArtisan;
  private MockHttpServletRequest requeteArtisanNonVerifie;
  private Long demandeId;

  @BeforeEach
  void preparer() {
    FakeSpecialiteRepository specialites = new FakeSpecialiteRepository();
    Long specialiteId = specialites.sauvegarder(new Specialite(1L, "Fuite", null)).getId();
    FakeUtilisateurRepository utilisateurs = new FakeUtilisateurRepository();
    Utilisateur client = utilisateurs.sauvegarder(utilisateur("c@exemple.fr", Role.CLIENT));
    Utilisateur artisan = utilisateurs.sauvegarder(utilisateur("a@exemple.fr", Role.ARTISAN));
    Utilisateur nonVerifie = utilisateurs.sauvegarder(utilisateur("n@exemple.fr", Role.ARTISAN));
    FakeAdresseRepository adresses = new FakeAdresseRepository();
    Long adresseId = adresses.sauvegarder(adresse(client.getId())).getId();
    FakeDemandeRepository demandes = new FakeDemandeRepository();
    FakeOffreRepository offres = new FakeOffreRepository();
    FakeProfilArtisanRepository profils = new FakeProfilArtisanRepository();
    ProfilArtisanService profilService =
        new ProfilArtisanService(profils, specialites, numeroSiret -> ResultatAnnuaire.ACTIF);
    creerProfil(profils, profilService, artisan.getId(), "10000000000008", specialiteId, true);
    creerProfil(profils, profilService, nonVerifie.getId(), "10000000000016", specialiteId, false);
    TransactionDirecte transaction = new TransactionDirecte();
    DemandeService demandeService =
        new DemandeService(
            demandes,
            offres,
            new AdresseService(adresses),
            new CatalogueService(
                new FakeCategorieMetierRepository(), specialites, new TransactionDirecte()),
            transaction);
    DemandeArtisanService demandeArtisanService =
        new DemandeArtisanService(demandes, offres, profilService);
    demandeArtisanController =
        new DemandeArtisanController(
            demandeArtisanService,
            new PieceJointeService(
                demandeService,
                demandeArtisanService,
                new FakePieceJointeRepository(),
                new FakeFileStorage(),
                transaction,
                contenu -> {}));
    offreArtisanController =
        new OffreArtisanController(
            new OffreArtisanService(
                demandeArtisanService,
                offres,
                transaction,
                NotificationsMuettes.pour(utilisateurs, profils)));
    offreClientController =
        new OffreClientController(
            new OffreClientService(demandeService, demandes, offres, profilService, transaction),
            new PhotosArtisansService(null, profils, utilisateurs, null));
    requeteClient = requetePour(client);
    requeteArtisan = requetePour(artisan);
    requeteArtisanNonVerifie = requetePour(nonVerifie);
    demandeId = demandeService.creer(client.getId(), commande(specialiteId, adresseId)).getId();
    demandeService.publier(client.getId(), demandeId);
  }

  @Test
  void l_artisan_voit_la_demande_propose_modifie_et_liste_ses_offres() {
    PageReponse<DemandeArtisanReponse> demandes =
        demandeArtisanController.lister(requeteArtisan, 0, 20);
    DemandeArtisanDetailReponse detail =
        demandeArtisanController.consulter(requeteArtisan, demandeId);

    OffreArtisanReponse offre =
        offreArtisanController.proposer(requeteArtisan, demandeId, corps(1_000L));
    OffreArtisanReponse modifiee =
        offreArtisanController.modifier(requeteArtisan, offre.id(), corps(2_000L));

    assertThat(demandes.total()).isEqualTo(1);
    assertThat(detail.demande().statut()).isEqualTo(StatutDemande.PUBLIEE);
    assertThat(detail.piecesJointes()).isEmpty();
    assertThat(modifiee.prixProposeCentimes()).isEqualTo(2_000L);
    assertThat(offreArtisanController.lister(requeteArtisan, null, 0, 20).total()).isEqualTo(1);
    assertThat(offreArtisanController.retirer(requeteArtisan, offre.id()).statut())
        .isEqualTo(StatutOffre.RETIREE);
  }

  @Test
  void un_artisan_non_verifie_ne_liste_rien() {
    assertThatThrownBy(() -> demandeArtisanController.lister(requeteArtisanNonVerifie, 0, 20))
        .isInstanceOf(AccesInterditException.class);
  }

  @Test
  void le_client_voit_l_offre_recue() {
    offreArtisanController.proposer(requeteArtisan, demandeId, corps(1_000L));

    PageReponse<OffreRecueReponse> recues =
        offreClientController.lister(requeteClient, demandeId, 0, 20);

    assertThat(recues.elements().getFirst().artisan().nomAffichage()).isEqualTo("Artisan Test");
  }

  private static void creerProfil(
      FakeProfilArtisanRepository profils,
      ProfilArtisanService service,
      Long utilisateurId,
      String siret,
      Long specialiteId,
      boolean verifie) {
    ProfilArtisan profil = new ProfilArtisan(utilisateurId, "Artisan Test", siret, "Lyon", null);
    profil.ajouterSpecialite(specialiteId, 4000L, 2);
    profil.choisirMoyensPaiement(List.of(MoyenPaiement.ESPECES));
    Long profilId = profils.sauvegarder(profil).getId();
    if (verifie) {
      profils.marquerVerifie(profilId);
    }
  }

  private static OffreRequete corps(Long prix) {
    return new OffreRequete(prix, "Intervention", 2.0, Instant.now().plus(Duration.ofDays(5)));
  }

  private static DemandeCommand commande(Long specialiteId, Long adresseId) {
    return new DemandeCommand(
        specialiteId,
        adresseId,
        "Fuite",
        "Desc",
        1L,
        2L,
        NiveauUrgence.NORMALE,
        Instant.now().plus(Duration.ofDays(3)),
        null);
  }

  private static MockHttpServletRequest requetePour(Utilisateur utilisateur) {
    MockHttpServletRequest requete = new MockHttpServletRequest();
    requete.setAttribute(UtilisateurCourant.ATTRIBUT_UTILISATEUR, utilisateur);
    return requete;
  }

  private static Utilisateur utilisateur(String email, Role role) {
    return new Utilisateur(email, "hache", "Durand", "Lea", null, role);
  }

  private static Adresse adresse(Long utilisateurId) {
    Instant maintenant = Instant.now();
    return new Adresse(
        null, utilisateurId, "1 rue A", "69001", "Lyon", "France", true, maintenant, maintenant);
  }
}
