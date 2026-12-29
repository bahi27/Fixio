package fr.bahi27.web.request;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.application.catalog.CatalogueService;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.request.DemandeService;
import fr.bahi27.application.request.PublicationDemandeService;
import fr.bahi27.application.user.AdresseService;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.StatutDemande;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class DemandeClientControllerTest {

  private DemandeClientController controller;
  private MockHttpServletRequest requete;
  private MockHttpServletRequest requeteAutreClient;
  private Long specialiteId;
  private Long adresseId;

  @BeforeEach
  void preparer() {
    FakeSpecialiteRepository specialites = new FakeSpecialiteRepository();
    specialiteId = specialites.sauvegarder(new Specialite(1L, "Fuite", null)).getId();
    FakeAdresseRepository adresses = new FakeAdresseRepository();
    FakeUtilisateurRepository utilisateurs = new FakeUtilisateurRepository();
    Utilisateur client = utilisateurs.sauvegarder(client("client@exemple.fr"));
    Utilisateur autre = utilisateurs.sauvegarder(client("autre@exemple.fr"));
    adresseId = adresses.sauvegarder(adresse(client.getId())).getId();
    DemandeService service =
        new DemandeService(
            new FakeDemandeRepository(),
            new FakeOffreRepository(),
            new AdresseService(adresses),
            new CatalogueService(
                new FakeCategorieMetierRepository(), specialites, new TransactionDirecte()),
            new TransactionDirecte());
    FakeProfilArtisanRepository profils = new FakeProfilArtisanRepository();
    PublicationDemandeService publication =
        new PublicationDemandeService(
            service,
            new ProfilArtisanService(profils, specialites, numeroSiret -> ResultatAnnuaire.ACTIF),
            NotificationsMuettes.pour(utilisateurs, profils));
    controller = new DemandeClientController(service, publication);
    requete = requetePour(client);
    requeteAutreClient = requetePour(autre);
  }

  @Test
  void creer_puis_consulter_rend_la_demande_en_brouillon() {
    DemandeClientReponse creee = controller.creer(requete, corps("Fuite"));

    DemandeClientReponse consultee = controller.consulter(requete, creee.id());

    assertThat(consultee.statut()).isEqualTo(StatutDemande.BROUILLON);
    assertThat(consultee.ville()).isEqualTo("Lyon");
    assertThat(consultee.codePostal()).isEqualTo("69001");
  }

  @Test
  void lister_rend_une_page_de_ses_demandes() {
    controller.creer(requete, corps("Premiere"));
    controller.creer(requete, corps("Seconde"));

    PageReponse<DemandeClientReponse> page = controller.lister(requete, null, 0, 1);

    assertThat(page.total()).isEqualTo(2);
    assertThat(page.elements()).hasSize(1);
    assertThat(page.taille()).isEqualTo(1);
  }

  @Test
  void lister_refuse_une_page_de_plus_de_cinquante() {
    assertThatThrownBy(() -> controller.lister(requete, null, 0, 51))
        .isInstanceOf(RegleMetierException.class);
  }

  @Test
  void modifier_publier_puis_annuler() {
    Long id = controller.creer(requete, corps("Fuite")).id();

    assertThat(controller.modifier(requete, id, corps("Fuite urgente")).titre())
        .isEqualTo("Fuite urgente");
    assertThat(controller.publier(requete, id).statut()).isEqualTo(StatutDemande.PUBLIEE);
    assertThat(controller.annuler(requete, id).statut()).isEqualTo(StatutDemande.ANNULEE);
  }

  @Test
  void la_demande_d_un_autre_client_est_introuvable() {
    Long id = controller.creer(requete, corps("Fuite")).id();

    assertThatThrownBy(() -> controller.consulter(requeteAutreClient, id))
        .isInstanceOf(RessourceIntrouvableException.class);
    assertThat(controller.lister(requeteAutreClient, null, 0, 20).total()).isZero();
  }

  private DemandeRequete corps(String titre) {
    return new DemandeRequete(
        specialiteId,
        adresseId,
        titre,
        "Description",
        10_000L,
        20_000L,
        NiveauUrgence.NORMALE,
        Instant.now().plus(Duration.ofDays(3)),
        null);
  }

  private static MockHttpServletRequest requetePour(Utilisateur utilisateur) {
    MockHttpServletRequest requete = new MockHttpServletRequest();
    requete.setAttribute(UtilisateurCourant.ATTRIBUT_UTILISATEUR, utilisateur);
    return requete;
  }

  private static Utilisateur client(String email) {
    return new Utilisateur(email, "hache", "Durand", "Lea", null, Role.CLIENT);
  }

  private static Adresse adresse(Long utilisateurId) {
    Instant maintenant = Instant.now();
    return new Adresse(
        null, utilisateurId, "1 rue A", "69001", "Lyon", "France", true, maintenant, maintenant);
  }
}
