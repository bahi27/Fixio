package fr.bahi27.application.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.audit.FakeAudit;
import fr.bahi27.application.request.TransactionDirecte;
import fr.bahi27.domain.catalog.DocumentVerification;
import fr.bahi27.domain.catalog.FormatDocument;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class VerificationArtisanServiceTest {

  private static final Acteur ADMIN = new Acteur(99L, "198.51.100.1");
  private static final Duration CONSERVATION = Duration.ofDays(7);

  private FakeProfilArtisanRepository profils;
  private FakeDocumentVerificationRepository documents;
  private FakeAudit audit;
  private TransactionDirecte transaction;
  private VerificationArtisanService service;
  private Long profilId;

  @BeforeEach
  void preparer() {
    profils = new FakeProfilArtisanRepository();
    documents = new FakeDocumentVerificationRepository();
    audit = new FakeAudit();
    transaction = new TransactionDirecte();
    service = new VerificationArtisanService(profils, documents, audit, transaction, CONSERVATION);
    profilId =
        new ProfilArtisanService(
                profils, new FakeSpecialiteRepository(), s -> ResultatAnnuaire.ACTIF)
            .creer(
                10L, new CreationProfilCommand("Plomberie Durand", "10000000000008", "Lyon", null))
            .getId();
  }

  @Test
  void verifie_un_profil_planifie_la_suppression_des_documents_et_journalise() {
    Long documentId =
        documents
            .sauvegarder(
                new DocumentVerification(
                    profilId, "kbis.pdf", FormatDocument.PDF, 10, false, Instant.now()))
            .getId();
    Instant avant = Instant.now();

    ProfilArtisan verifie = service.decider(ADMIN, profilId, StatutVerification.VERIFIE, null);

    assertTrue(verifie.estVerifie());
    Instant suppression = documents.trouverParId(documentId).orElseThrow().getSupprimerApres();
    assertTrue(!suppression.isBefore(avant.plus(CONSERVATION)));
    EvenementAudit evenement = audit.evenements().getFirst();
    assertEquals(ActionAudit.ARTISAN_VERIFIE, evenement.action());
    assertEquals(profilId, evenement.cibleId());
    assertEquals(99L, evenement.acteurId());
    assertEquals(1, transaction.nombreAppels());
  }

  @Test
  void refuse_avec_un_motif_visible_et_journalise() {
    ProfilArtisan refuse =
        service.decider(ADMIN, profilId, StatutVerification.REFUSE, "Kbis de plus de trois mois");

    assertEquals(StatutVerification.REFUSE, refuse.getStatutVerification());
    assertEquals("Kbis de plus de trois mois", refuse.getSuivi().motifRefus());
    assertEquals(ActionAudit.ARTISAN_REFUSE, audit.evenements().getFirst().action());
    assertEquals(EvenementAudit.MOTIF_FOURNI, audit.evenements().getFirst().detail());
  }

  @Test
  void un_refus_sans_motif_ou_une_cible_invalide_ne_change_rien() {
    assertThrows(
        RegleMetierException.class,
        () -> service.decider(ADMIN, profilId, StatutVerification.REFUSE, " "));
    assertThrows(
        RegleMetierException.class,
        () -> service.decider(ADMIN, profilId, StatutVerification.EN_ATTENTE, null));
    assertThrows(RegleMetierException.class, () -> service.decider(ADMIN, profilId, null, null));
    assertEquals(
        StatutVerification.EN_ATTENTE,
        profils.trouverParId(profilId).orElseThrow().getStatutVerification());
    assertTrue(audit.evenements().isEmpty());
  }

  @Test
  void un_profil_deja_decide_ou_absent_est_refuse() {
    service.decider(ADMIN, profilId, StatutVerification.VERIFIE, null);

    assertThrows(
        RegleMetierException.class,
        () -> service.decider(ADMIN, profilId, StatutVerification.REFUSE, "Kbis illisible"));
    RessourceIntrouvableException absent =
        assertThrows(
            RessourceIntrouvableException.class,
            () -> service.decider(ADMIN, 999L, StatutVerification.VERIFIE, null));
    assertEquals("Profil artisan introuvable", absent.getMessage());
  }

  @Test
  void apres_un_refus_l_artisan_demande_un_nouvel_examen() {
    service.decider(ADMIN, profilId, StatutVerification.REFUSE, "Kbis illisible");

    ProfilArtisan reexamen = service.demanderReexamen(10L);

    assertEquals(StatutVerification.EN_ATTENTE, reexamen.getStatutVerification());
    assertNull(reexamen.getSuivi().motifRefus());
    assertThrows(RegleMetierException.class, () -> service.demanderReexamen(10L));
    assertThrows(RessourceIntrouvableException.class, () -> service.demanderReexamen(404L));
  }
}
