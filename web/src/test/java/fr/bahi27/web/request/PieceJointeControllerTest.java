package fr.bahi27.web.request;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.application.catalog.CatalogueService;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.request.DemandeArtisanService;
import fr.bahi27.application.request.DemandeCommand;
import fr.bahi27.application.request.DemandeService;
import fr.bahi27.application.request.PieceJointeService;
import fr.bahi27.application.user.AdresseService;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.user.Adresse;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.web.common.FakeAdresseRepository;
import fr.bahi27.web.common.FakeCategorieMetierRepository;
import fr.bahi27.web.common.FakeProfilArtisanRepository;
import fr.bahi27.web.common.FakeSpecialiteRepository;
import fr.bahi27.web.common.FakeUtilisateurRepository;
import fr.bahi27.web.common.UtilisateurCourant;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.time.Instant;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;

class PieceJointeControllerTest {

  private static final byte[] JPEG = jpeg();

  private PieceJointeClientController clientController;
  private PieceJointeArtisanController artisanController;
  private MockHttpServletRequest requeteClient;
  private MockHttpServletRequest requeteArtisan;
  private Long demandeId;

  @BeforeEach
  void preparer() {
    FakeSpecialiteRepository specialites = new FakeSpecialiteRepository();
    Long specialiteId = specialites.sauvegarder(new Specialite(1L, "Fuite", null)).getId();
    FakeAdresseRepository adresses = new FakeAdresseRepository();
    FakeUtilisateurRepository utilisateurs = new FakeUtilisateurRepository();
    Utilisateur client = utilisateurs.sauvegarder(utilisateur("c@exemple.fr", Role.CLIENT));
    Utilisateur artisan = utilisateurs.sauvegarder(utilisateur("a@exemple.fr", Role.ARTISAN));
    Long adresseId = adresses.sauvegarder(adresse(client.getId())).getId();
    FakeDemandeRepository demandes = new FakeDemandeRepository();
    FakeOffreRepository offres = new FakeOffreRepository();
    TransactionDirecte transaction = new TransactionDirecte();
    DemandeService demandeService =
        new DemandeService(
            demandes,
            offres,
            new AdresseService(adresses),
            new CatalogueService(
                new FakeCategorieMetierRepository(), specialites, new TransactionDirecte()),
            transaction);
    PieceJointeService service =
        new PieceJointeService(
            demandeService,
            new DemandeArtisanService(
                demandes,
                offres,
                new ProfilArtisanService(
                    new FakeProfilArtisanRepository(),
                    specialites,
                    numeroSiret -> ResultatAnnuaire.ACTIF)),
            new FakePieceJointeRepository(),
            new FakeFileStorage(),
            transaction,
            contenu -> {});
    clientController = new PieceJointeClientController(service);
    artisanController = new PieceJointeArtisanController(service);
    requeteClient = requetePour(client);
    requeteArtisan = requetePour(artisan);
    demandeId =
        demandeService
            .creer(
                client.getId(),
                new DemandeCommand(
                    specialiteId,
                    adresseId,
                    "Fuite",
                    "Desc",
                    1L,
                    2L,
                    NiveauUrgence.NORMALE,
                    Instant.now().plus(Duration.ofDays(2)),
                    null))
            .getId();
  }

  @Test
  void ajouter_lister_telecharger_puis_supprimer() throws Exception {
    PieceJointeReponse piece =
        clientController.ajouter(
            requeteClient,
            demandeId,
            new MockMultipartFile("fichier", "evier.jpg", "text/html", JPEG));

    assertThat(piece.typeMime()).isEqualTo("image/jpeg");
    assertThat(clientController.lister(requeteClient, demandeId)).hasSize(1);

    ResponseEntity<InputStreamResource> reponse =
        clientController.telecharger(requeteClient, demandeId, piece.id());
    assertThat(reponse.getHeaders().getContentType().toString()).isEqualTo("image/jpeg");
    assertThat(reponse.getHeaders().getFirst("X-Content-Type-Options")).isEqualTo("nosniff");
    assertThat(reponse.getHeaders().getContentDisposition().isAttachment()).isTrue();
    assertThat(reponse.getHeaders().getContentDisposition().getFilename()).isEqualTo("evier.jpg");
    assertThat(reponse.getBody().getInputStream().readAllBytes())
        .hasSize(Math.toIntExact(piece.tailleOctets()));

    clientController.supprimer(requeteClient, demandeId, piece.id());
    assertThat(clientController.lister(requeteClient, demandeId)).isEmpty();
  }

  @Test
  void un_artisan_sans_droit_recoit_introuvable() {
    PieceJointeReponse piece =
        clientController.ajouter(
            requeteClient,
            demandeId,
            new MockMultipartFile("fichier", "a.jpg", "image/jpeg", JPEG));

    assertThatThrownBy(() -> artisanController.telecharger(requeteArtisan, demandeId, piece.id()))
        .isInstanceOf(RessourceIntrouvableException.class);
  }

  private static byte[] jpeg() {
    try {
      ByteArrayOutputStream sortie = new ByteArrayOutputStream();
      ImageIO.write(new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB), "jpg", sortie);
      return sortie.toByteArray();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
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
