package fr.bahi27.application.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.catalog.StatutVerification;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HabilitationArtisanServiceTest {

  private static final Long UTILISATEUR = 10L;

  private FakeProfilArtisanRepository profilRepository;
  private ProfilArtisanService service;

  @BeforeEach
  void preparer() {
    profilRepository = new FakeProfilArtisanRepository();
    FakeSpecialiteRepository specialiteRepository = new FakeSpecialiteRepository();
    specialiteRepository.sauvegarder(new Specialite(1L, "Fuite d'eau", null));
    specialiteRepository.sauvegarder(new Specialite(1L, "Debouchage", null));
    service =
        new ProfilArtisanService(
            profilRepository, specialiteRepository, numeroSiret -> ResultatAnnuaire.ACTIF);
  }

  @Test
  void un_utilisateur_sans_profil_n_est_habilite_a_rien() {
    HabilitationArtisan habilitation = service.consulterHabilitation(UTILISATEUR);

    assertNull(habilitation.profilId());
    assertFalse(habilitation.verifie());
    assertTrue(habilitation.specialiteIds().isEmpty());
  }

  @Test
  void l_habilitation_reprend_le_profil_le_statut_et_les_specialites() {
    ProfilArtisan profil =
        new ProfilArtisan(UTILISATEUR, "Plomberie Durand", "10000000000008", "Lyon", null);
    profil.ajouterSpecialite(1L, 4500L, 3);
    profil.ajouterSpecialite(2L, 5000L, 1);
    Long profilId = profilRepository.sauvegarder(profil).getId();

    HabilitationArtisan enAttente = service.consulterHabilitation(UTILISATEUR);
    service.verifier(profilId, StatutVerification.VERIFIE);
    HabilitationArtisan verifie = service.consulterHabilitation(UTILISATEUR);

    assertEquals(profilId, enAttente.profilId());
    assertFalse(enAttente.verifie());
    assertTrue(verifie.verifie());
    assertEquals(List.of(1L, 2L), verifie.specialiteIds());
  }

  @Test
  void les_artisans_publics_portent_le_tarif_de_la_specialite_demandee() {
    ProfilArtisan profil =
        new ProfilArtisan(UTILISATEUR, "Plomberie Durand", "10000000000008", "Lyon", null);
    profil.ajouterSpecialite(1L, 4500L, 3);
    Long profilId = profilRepository.sauvegarder(profil).getId();

    List<ArtisanPublic> pourFuite = service.consulterArtisansPublics(List.of(profilId), 1L);
    List<ArtisanPublic> pourAutre = service.consulterArtisansPublics(List.of(profilId, 99L), 2L);

    assertEquals(
        List.of(new ArtisanPublic(profilId, "Plomberie Durand", 0.0, 4500L, "Lyon")), pourFuite);
    assertEquals(1, pourAutre.size());
    assertNull(pourAutre.getFirst().tarifHoraireIndicatifCentimes());
  }
}
