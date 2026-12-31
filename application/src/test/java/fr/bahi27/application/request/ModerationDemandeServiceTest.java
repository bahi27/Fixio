package fr.bahi27.application.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.audit.FakeAudit;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.FiltreDemandes;
import fr.bahi27.domain.request.FiltreOffres;
import fr.bahi27.domain.request.LieuDemande;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.StatutOffre;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ModerationDemandeServiceTest {

  private static final Acteur ADMIN = new Acteur(1L, "198.51.100.1");
  private static final PageRequete PAGE = new PageRequete(0, 20);

  private FakeDemandeRepository demandes;
  private FakeOffreRepository offres;
  private FakeAudit audit;
  private ModerationDemandeService service;
  private Long demandeId;

  @BeforeEach
  void preparer() {
    demandes = new FakeDemandeRepository();
    offres = new FakeOffreRepository();
    audit = new FakeAudit();
    service = new ModerationDemandeService(demandes, offres, audit, new TransactionDirecte());
    Instant maintenant = Instant.now();
    Demande demande =
        new Demande(
            10L,
            7L,
            new LieuDemande(1L, "75011", "Paris"),
            "Fuite",
            "Sous l'evier",
            1L,
            2L,
            NiveauUrgence.NORMALE,
            maintenant.plus(Duration.ofDays(3)),
            maintenant);
    demande.publier(maintenant);
    demandeId = demandes.sauvegarder(demande).getId();
    offres.sauvegarder(
        new Offre(demandeId, 5L, 100L, null, 1.0, maintenant.plus(Duration.ofDays(2)), maintenant));
  }

  @Test
  void masquer_cache_la_demande_aux_artisans_et_journalise_le_motif() {
    Demande masquee = service.masquer(ADMIN, demandeId, "Annonce frauduleuse");

    assertTrue(masquee.estMasquee());
    assertTrue(demandes.trouverPubliees(List.of(7L), Set.of(), PAGE).elements().isEmpty());
    assertEquals(ActionAudit.DEMANDE_MASQUEE, audit.evenements().getFirst().action());
    assertEquals(EvenementAudit.MOTIF_FOURNI, audit.evenements().getFirst().detail());
    assertEquals(
        1, service.listerDemandes(new FiltreDemandes(null, null, null, true), PAGE).total());
  }

  @Test
  void demasquer_rend_la_demande_et_journalise() {
    service.masquer(ADMIN, demandeId, null);

    Demande visible = service.demasquer(ADMIN, demandeId);

    assertFalse(visible.estMasquee());
    assertEquals(ActionAudit.DEMANDE_DEMASQUEE, audit.evenements().get(1).action());
    assertNull(audit.evenements().get(1).detail());
  }

  @Test
  void erreurs_sans_journal() {
    assertThrows(RegleMetierException.class, () -> service.demasquer(ADMIN, demandeId));
    assertThrows(RessourceIntrouvableException.class, () -> service.masquer(ADMIN, 999L, null));
    assertTrue(audit.evenements().isEmpty());
  }

  @Test
  void listes_avec_ou_sans_filtre() {
    assertEquals(1, service.listerDemandes(null, PAGE).total());
    assertEquals(1, service.listerOffres(null, PAGE).total());
    assertEquals(
        0, service.listerOffres(new FiltreOffres(StatutOffre.RETIREE, null, null), PAGE).total());
    assertEquals(1, service.listerOffres(new FiltreOffres(null, demandeId, 5L), PAGE).total());
  }
}
