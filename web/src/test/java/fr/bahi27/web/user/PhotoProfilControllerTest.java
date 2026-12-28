package fr.bahi27.web.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.application.user.PhotoProfilService;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.web.common.UtilisateurCourant;
import fr.bahi27.web.mission.MissionArtisanController;
import fr.bahi27.web.mission.ScenarioMission;
import fr.bahi27.web.request.FakeFileStorage;
import fr.bahi27.web.request.OffreClientController;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;

/** Photo du titulaire, et photo de l'autre personne par une offre ou une mission. */
class PhotoProfilControllerTest {

  private final ScenarioMission scenario = new ScenarioMission();
  private final PhotoProfilController sienne =
      new PhotoProfilController(
          new PhotoProfilService(
              scenario.utilisateurs, new FakeFileStorage(), contenu -> {}, scenario.transaction));
  private final MissionArtisanController missions =
      new MissionArtisanController(scenario.artisanService, scenario.photosMission);
  private final OffreClientController offres =
      new OffreClientController(scenario.offresRecues, scenario.photosArtisans);

  @Test
  void la_reponse_donne_l_adresse_de_la_photo_puis_plus_rien_une_fois_retiree() throws IOException {
    MockHttpServletRequest requete = requetePour(scenario.client.getId());

    UtilisateurReponse reponse = sienne.enregistrer(requete, png());

    assertThat(reponse.photo()).startsWith("/api/utilisateurs/moi/photo?v=");
    assertThat(sienne.lire(requete).getHeaders().getCacheControl()).contains("no-store");
    sienne.supprimer(requete);
    assertThatThrownBy(() -> sienne.lire(requete))
        .isInstanceOf(RessourceIntrouvableException.class);
  }

  @Test
  void sans_photo_ou_sans_lien_avec_la_personne_la_reponse_est_la_meme() {
    Long missionId = scenario.accepter();
    MockHttpServletRequest artisan = requetePour(scenario.artisan.getId());
    MockHttpServletRequest intrus = requetePour(scenario.autreClient.getId());

    assertThatThrownBy(() -> missions.photo(artisan, missionId))
        .isInstanceOf(RessourceIntrouvableException.class);
    assertThatThrownBy(() -> offres.photo(intrus, scenario.demandeId, scenario.offreId))
        .isInstanceOf(RessourceIntrouvableException.class);
  }

  private MockHttpServletRequest requetePour(Long utilisateurId) {
    MockHttpServletRequest requete = new MockHttpServletRequest();
    requete.setAttribute(
        UtilisateurCourant.ATTRIBUT_UTILISATEUR,
        scenario.utilisateurs.trouverParId(utilisateurId).orElseThrow());
    return requete;
  }

  private static MockMultipartFile png() throws IOException {
    ByteArrayOutputStream sortie = new ByteArrayOutputStream();
    ImageIO.write(new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB), "png", sortie);
    return new MockMultipartFile("fichier", "moi.png", "image/png", sortie.toByteArray());
  }
}
