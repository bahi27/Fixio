package fr.bahi27.application.mission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.request.DemandeArtisanService;
import fr.bahi27.domain.catalog.ProfilArtisan;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class AccueilServiceTest {

  private final ScenarioMission scenario = new ScenarioMission();
  private final AccueilService service =
      new AccueilService(
          scenario.demandes,
          scenario.offres,
          scenario.missions,
          scenario.profils,
          scenario.profilService,
          new DemandeArtisanService(scenario.demandes, scenario.offres, scenario.profilService),
          scenario.transaction);

  @Test
  void le_client_voit_les_offres_en_attente_de_sa_demande_et_leurs_auteurs() {
    AccueilClient accueil = service.pourClient(scenario.client.getId());

    assertEquals(1, accueil.demandes().size());
    LigneDemande ligne = accueil.demandes().getFirst();
    assertEquals(2, ligne.offresEnAttente().size());
    assertEquals(
        List.of("Plomberie Durand", "Plomberie Martin"),
        ligne.artisansEnAttente().stream().map(ProfilArtisan::getNomAffichage).toList());
    assertNull(ligne.mission());
    assertNull(accueil.prochainRendezVous());
  }

  @Test
  void une_fois_l_offre_acceptee_et_datee_le_client_voit_l_artisan_et_son_rendez_vous() {
    Long missionId = scenario.accepter();
    Instant date = Instant.now().plus(Duration.ofDays(2));
    scenario.artisanService.planifier(scenario.artisan.getId(), missionId, date);

    AccueilClient accueil = service.pourClient(scenario.client.getId());

    LigneDemande ligne = accueil.demandes().getFirst();
    assertTrue(ligne.offresEnAttente().isEmpty());
    assertEquals(missionId, ligne.mission().getId());
    assertEquals("Plomberie Durand", ligne.artisanRetenu().getNomAffichage());
    assertEquals("Fuite sous evier", accueil.prochainRendezVous().titreDemande());
    assertEquals(date, accueil.prochainRendezVous().mission().getDatePlanifiee());
  }

  @Test
  void une_mission_sans_date_n_est_pas_un_prochain_rendez_vous() {
    scenario.accepter();

    assertNull(service.pourClient(scenario.client.getId()).prochainRendezVous());
  }

  @Test
  void un_autre_client_ne_voit_rien_des_demandes_d_autrui() {
    scenario.accepter();

    AccueilClient accueil = service.pourClient(scenario.autreClient.getId());

    assertTrue(accueil.demandes().isEmpty());
    assertNull(accueil.prochainRendezVous());
  }

  @Test
  void l_artisan_retenu_voit_son_rendez_vous_avec_le_titre_et_la_ville_seulement() {
    Long missionId = scenario.accepter();

    AccueilArtisan accueil = service.pourArtisan(scenario.artisan.getId());

    assertEquals(1, accueil.rendezVous().size());
    RendezVous rendezVous = accueil.rendezVous().getFirst();
    assertEquals(missionId, rendezVous.mission().getId());
    assertEquals("Fuite sous evier", rendezVous.titreDemande());
    assertEquals("Lyon", rendezVous.ville());
    assertTrue(service.pourArtisan(scenario.autreArtisan.getId()).rendezVous().isEmpty());
  }

  @Test
  void un_artisan_non_verifie_ne_recoit_aucune_nouvelle_demande() {
    AccueilArtisan accueil = service.pourArtisan(scenario.artisan.getId());

    assertFalse(accueil.profilVerifie());
    assertTrue(accueil.nouvellesDemandes().isEmpty());
  }
}
