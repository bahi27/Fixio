package fr.bahi27.application.mission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.user.Utilisateur;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MissionConsultationServiceTest {

  private static final PageRequete PAGE = new PageRequete(0, 20);

  private ScenarioMission scenario;
  private Long client;
  private Long artisan;
  private Long missionId;

  @BeforeEach
  void preparer() {
    scenario = new ScenarioMission();
    client = scenario.client.getId();
    artisan = scenario.artisan.getId();
    missionId = scenario.accepter();
  }

  @Test
  void chaque_participant_a_de_quoi_joindre_l_autre() {
    MissionPourClient vueClient = scenario.clientService.consulterSienne(client, missionId);
    MissionPourArtisan vueArtisan = scenario.artisanService.consulterSienne(artisan, missionId);

    assertEquals("Plomberie Durand", vueClient.artisanNomAffichage());
    assertEquals("0600000002", vueClient.artisanTelephone());
    assertEquals("Fuite sous evier", vueClient.titreDemande());
    assertEquals("Lea", vueArtisan.clientPrenom());
    assertEquals("0600000001", vueArtisan.clientTelephone());
    assertEquals(scenario.demandeId, vueArtisan.demandeId());
  }

  @Test
  void un_changement_de_telephone_est_vu_tout_de_suite() {
    Utilisateur compte = scenario.utilisateurs.trouverParId(client).orElseThrow();
    compte.modifierIdentite("Legalissime", "Lea", "0699999999");
    scenario.utilisateurs.sauvegarder(compte);

    assertEquals(
        "0699999999",
        scenario.artisanService.consulterSienne(artisan, missionId).clientTelephone());
  }

  @Test
  void les_coordonnees_disparaissent_quand_la_mission_est_finie() {
    scenario.artisanService.annuler(artisan, missionId);

    MissionPourClient vueClient = scenario.clientService.consulterSienne(client, missionId);
    MissionPourArtisan vueArtisan = scenario.artisanService.consulterSienne(artisan, missionId);

    assertEquals("Plomberie Durand", vueClient.artisanNomAffichage());
    assertNull(vueClient.artisanTelephone());
    assertNull(vueArtisan.clientPrenom());
    assertNull(vueArtisan.clientTelephone());
  }

  @Test
  void seuls_les_participants_consultent_et_listent_la_mission() {
    assertEquals(1, scenario.clientService.listerSiennes(client, null, PAGE).total());
    assertEquals(1, scenario.artisanService.listerSiennes(artisan, null, PAGE).total());
    assertEquals(
        0, scenario.clientService.listerSiennes(scenario.autreClient.getId(), null, PAGE).total());
    assertEquals(
        0,
        scenario.artisanService.listerSiennes(scenario.autreArtisan.getId(), null, PAGE).total());
    assertThrows(
        RessourceIntrouvableException.class,
        () -> scenario.clientService.consulterSienne(scenario.autreClient.getId(), missionId));
    assertThrows(
        RessourceIntrouvableException.class,
        () -> scenario.artisanService.consulterSienne(scenario.autreArtisan.getId(), missionId));
  }

  @Test
  void un_profil_artisan_absent_est_introuvable() {
    assertThrows(
        RessourceIntrouvableException.class, () -> scenario.profilService.consulterRetenu(999L));
  }
}
