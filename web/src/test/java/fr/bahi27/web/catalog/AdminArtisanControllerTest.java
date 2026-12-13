package fr.bahi27.web.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.application.catalog.CreationProfilCommand;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.web.common.FakeProfilArtisanRepository;
import fr.bahi27.web.common.FakeSpecialiteRepository;
import fr.bahi27.web.common.PageReponse;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AdminArtisanControllerTest {

  private static final Long UTILISATEUR = 1L;
  private static final String SIRET = "10000000000008";

  private ProfilArtisanService service;
  private AdminArtisanController controller;
  private Long profilId;

  @BeforeEach
  void preparer() {
    service =
        new ProfilArtisanService(
            new FakeProfilArtisanRepository(),
            new FakeSpecialiteRepository(),
            numeroSiret -> ResultatAnnuaire.ACTIF);
    controller = new AdminArtisanController(service);
    profilId =
        service
            .creer(
                UTILISATEUR,
                new CreationProfilCommand("Plomberie Durand", SIRET, "Marseille", null))
            .getId();
  }

  @Test
  void liste_les_profils_du_statut_demande() {
    PageReponse<ArtisanAVerifierReponse> enAttente =
        controller.lister(StatutVerification.EN_ATTENTE, 0, 20);

    assertEquals(1, enAttente.total());
    assertEquals(SIRET, enAttente.elements().getFirst().numeroSiret());
    assertEquals(0, controller.lister(StatutVerification.VERIFIE, 0, 20).total());
    assertThrows(
        RegleMetierException.class, () -> controller.lister(StatutVerification.VERIFIE, 0, 51));
  }

  /** Vue d'un autre role que le proprietaire : tout champ ajoute doit etre voulu. */
  @Test
  void la_vue_de_l_administrateur_a_exactement_ces_champs() {
    List<String> champs =
        Arrays.stream(ArtisanAVerifierReponse.class.getRecordComponents())
            .map(RecordComponent::getName)
            .toList();

    assertEquals(
        List.of(
            "id",
            "nomAffichage",
            "numeroSiret",
            "villeIntervention",
            "description",
            "statutVerification",
            "resultatAnnuaire",
            "creeLe"),
        champs);
  }

  @Test
  void verifie_un_profil_en_attente() {
    ProfilArtisanReponse reponse =
        controller.verifier(profilId, new VerificationArtisanRequete(StatutVerification.VERIFIE));

    assertEquals(StatutVerification.VERIFIE, reponse.statutVerification());
  }

  @Test
  void refuse_un_profil_en_attente() {
    ProfilArtisanReponse reponse =
        controller.verifier(profilId, new VerificationArtisanRequete(StatutVerification.REFUSE));

    assertEquals(StatutVerification.REFUSE, reponse.statutVerification());
  }

  @Test
  void refuse_une_seconde_verification() {
    controller.verifier(profilId, new VerificationArtisanRequete(StatutVerification.VERIFIE));

    assertThrows(
        RegleMetierException.class,
        () ->
            controller.verifier(
                profilId, new VerificationArtisanRequete(StatutVerification.REFUSE)));
  }

  @Test
  void refuse_un_profil_inexistant() {
    assertThrows(
        RessourceIntrouvableException.class,
        () ->
            controller.verifier(999L, new VerificationArtisanRequete(StatutVerification.VERIFIE)));
  }
}
