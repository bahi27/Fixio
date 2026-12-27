package fr.bahi27.application.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.audit.FakeAudit;
import fr.bahi27.application.request.TransactionDirecte;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.user.FiltreUtilisateurs;
import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AdministrationUtilisateurServiceTest {

  private static final Acteur ADMIN = new Acteur(1L, "198.51.100.1");

  private FakeUtilisateurRepository utilisateurs;
  private FakeJetonRepository jetons;
  private FakeAudit audit;
  private AdministrationUtilisateurService service;
  private Long clientId;

  @BeforeEach
  void preparer() {
    utilisateurs = new FakeUtilisateurRepository();
    jetons = new FakeJetonRepository();
    audit = new FakeAudit();
    service =
        new AdministrationUtilisateurService(utilisateurs, jetons, audit, new TransactionDirecte());
    clientId = creer("client@exemple.fr", Role.CLIENT).getId();
    creer("artisan@exemple.fr", Role.ARTISAN);
  }

  @Test
  void suspendre_change_le_statut_revoque_les_sessions_et_journalise_le_motif() {
    Instant maintenant = Instant.now();
    jetons.sauvegarder(new Jeton(clientId, "a", maintenant, maintenant.plusSeconds(60)));
    jetons.sauvegarder(new Jeton(clientId, "b", maintenant, maintenant.plusSeconds(60)));

    Utilisateur suspendu = service.suspendre(ADMIN, clientId, "Abus signale");

    assertEquals(StatutUtilisateur.SUSPENDU, suspendu.getStatut());
    assertEquals(0, jetons.taille());
    EvenementAudit evenement = audit.evenements().getFirst();
    assertEquals(ActionAudit.UTILISATEUR_SUSPENDU, evenement.action());
    assertEquals(clientId, evenement.cibleId());
    assertEquals(EvenementAudit.MOTIF_FOURNI, evenement.detail());
    assertEquals(1L, evenement.acteurId());
  }

  @Test
  void ouvrir_la_fiche_d_un_compte_est_inscrit_au_journal() {
    Utilisateur fiche = service.consulter(ADMIN, clientId);

    assertEquals("client@exemple.fr", fiche.getEmail());
    EvenementAudit evenement = audit.evenements().getFirst();
    assertEquals(ActionAudit.COMPTE_CONSULTE, evenement.action());
    assertEquals(clientId, evenement.cibleId());
    assertEquals(1L, evenement.acteurId());
  }

  @Test
  void reactiver_une_suspension_et_journaliser() {
    service.suspendre(ADMIN, clientId, null);

    Utilisateur reactive = service.reactiver(ADMIN, clientId);

    assertEquals(StatutUtilisateur.ACTIF, reactive.getStatut());
    assertEquals(ActionAudit.UTILISATEUR_REACTIVE, audit.evenements().get(1).action());
  }

  @Test
  void un_administrateur_ne_peut_pas_etre_suspendu_et_rien_n_est_journalise() {
    Long adminId = creer("admin@exemple.fr", Role.ADMIN).getId();

    assertThrows(RegleMetierException.class, () -> service.suspendre(ADMIN, adminId, null));
    assertTrue(audit.evenements().isEmpty());
  }

  @Test
  void un_compte_inconnu_donne_une_ressource_introuvable() {
    assertThrows(RessourceIntrouvableException.class, () -> service.suspendre(ADMIN, 999L, null));
    assertThrows(RessourceIntrouvableException.class, () -> service.reactiver(ADMIN, 999L));
  }

  @Test
  void reactiver_un_compte_actif_est_refuse() {
    assertThrows(RegleMetierException.class, () -> service.reactiver(ADMIN, clientId));
  }

  @Test
  void lister_filtre_et_accepte_un_filtre_absent() {
    PageRequete page = new PageRequete(0, 20);

    assertEquals(2, service.lister(null, page).total());
    assertEquals(1, service.lister(new FiltreUtilisateurs(Role.ARTISAN, null, null), page).total());
  }

  private Utilisateur creer(String email, Role role) {
    return utilisateurs.sauvegarder(new Utilisateur(email, "hache", "Nom", "Prenom", null, role));
  }
}
