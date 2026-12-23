package fr.bahi27.application.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.mission.ScenarioMission;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.common.AccesInterditException;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.CompteVersement;
import fr.bahi27.domain.payment.EtatCompteVersement;
import fr.bahi27.domain.payment.PrestataireIndisponibleException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CompteVersementServiceTest {

  private final MontagePaiement montage = new MontagePaiement();
  private final ScenarioMission scenario = montage.scenario;
  private final CompteVersementService service = montage.comptesVersement;
  private Acteur artisan;
  private Long profilId;

  @BeforeEach
  void preparer() {
    artisan = new Acteur(scenario.artisan.getId(), "203.0.113.4");
    ProfilArtisan profil =
        scenario.profils.trouverParUtilisateur(artisan.utilisateurId()).orElseThrow();
    profil.verifier();
    profilId = scenario.profils.sauvegarder(profil).getId();
    montage.prestataire.etatCompte = EtatCompteVersement.EN_ATTENTE;
  }

  @Test
  void l_activation_cree_le_compte_une_seule_fois_et_rend_un_lien_neuf_a_chaque_fois() {
    assertTrue(service.consulter(artisan.utilisateurId()).isEmpty());

    String lien = service.activer(artisan);
    String encore = service.activer(artisan);

    assertEquals(
        "https://connect.test/acct_"
            + profilId
            + "?retour="
            + "https://site.test/artisan/versements?retour=1",
        lien);
    assertEquals(lien, encore);
    assertEquals(1, montage.prestataire.comptes.size());
    assertEquals("compte-versement-v2-" + profilId, montage.prestataire.cles.getFirst());
    assertEquals(scenario.artisan.getEmail(), montage.prestataire.emails.getFirst());
    CompteVersement compte = service.consulter(artisan.utilisateurId()).orElseThrow();
    assertEquals(EtatCompteVersement.EN_ATTENTE, compte.getEtat());
    assertEquals(ActionAudit.COMPTE_VERSEMENT_CREE, montage.audit.evenements().getFirst().action());
    assertEquals(1, montage.audit.evenements().size());
  }

  @Test
  void sans_profil_verifie_ou_sans_prestataire_rien_n_est_cree() {
    Acteur client = new Acteur(scenario.client.getId(), null);
    assertThrows(AccesInterditException.class, () -> service.activer(client));
    Acteur nonVerifie = new Acteur(scenario.autreArtisan.getId(), null);
    assertThrows(AccesInterditException.class, () -> service.activer(nonVerifie));
    montage.prestataire.actif = false;
    assertFalse(service.estActif());
    assertThrows(RegleMetierException.class, () -> service.activer(artisan));
    assertTrue(montage.prestataire.comptes.isEmpty());
    assertTrue(service.consulter(client.utilisateurId()).isEmpty());
  }

  @Test
  void le_retour_relit_l_etat_et_journalise_seulement_un_changement() {
    assertTrue(service.actualiser(artisan.utilisateurId()).isEmpty());
    service.activer(artisan);
    assertEquals(
        EtatCompteVersement.EN_ATTENTE,
        service.actualiser(artisan.utilisateurId()).orElseThrow().getEtat());
    montage.prestataire.etatCompte = EtatCompteVersement.ACTIF;

    CompteVersement actif = service.actualiser(artisan.utilisateurId()).orElseThrow();

    assertEquals(EtatCompteVersement.ACTIF, actif.getEtat());
    assertTrue(service.estActifPourProfil(profilId));
    assertEquals(2, montage.audit.evenements().size());
    assertEquals("ACTIF", montage.audit.evenements().getLast().detail());
    assertEquals(1, service.lister(EtatCompteVersement.ACTIF, new PageRequete(0, 20)).total());
  }

  @Test
  void un_evenement_de_compte_fait_relire_l_etat_chez_le_prestataire_et_ignore_un_compte_inconnu() {
    service.activer(artisan);
    String externe = "acct_" + profilId;
    montage.prestataire.etatCompte = EtatCompteVersement.RESTREINT;

    montage.reception.recevoir("evt_c|COMPTE_MIS_A_JOUR|||" + externe + "||", "signe");
    montage.reception.recevoir("evt_x|COMPTE_MIS_A_JOUR|||acct_inconnu||", "signe");
    service.appliquerEtat(null, EtatCompteVersement.ACTIF);
    service.appliquerEtat(externe, null);

    assertEquals(
        EtatCompteVersement.RESTREINT,
        service.consulter(artisan.utilisateurId()).orElseThrow().getEtat());
    assertFalse(service.estActifPourProfil(profilId));
  }

  @Test
  void un_refus_du_prestataire_ne_bloque_pas_la_tentative_suivante() {
    montage.prestataire.enPanne = true;
    assertThrows(PrestataireIndisponibleException.class, () -> service.activer(artisan));
    assertTrue(service.consulter(artisan.utilisateurId()).isEmpty());

    montage.prestataire.enPanne = false;
    service.activer(artisan);

    assertEquals(
        "acct_" + profilId,
        service.consulter(artisan.utilisateurId()).orElseThrow().getCompteExterne());
    assertEquals(List.of("compte-versement-v2-" + profilId), montage.prestataire.cles);
  }

  @Test
  void un_double_clic_ne_cree_qu_un_compte() {
    montage.prestataire.pendantCreationCompte = () -> service.activer(artisan);

    service.activer(artisan);

    assertEquals(1, service.lister(null, new PageRequete(0, 20)).total());
    assertEquals(
        1,
        montage.audit.evenements().stream()
            .filter(e -> e.action() == ActionAudit.COMPTE_VERSEMENT_CREE)
            .count());
    assertEquals(1, montage.prestataire.cles.stream().distinct().count());
  }
}
