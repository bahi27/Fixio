package fr.bahi27.web.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.application.audit.JournalAuditService;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.CibleAudit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.FiltreAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.web.common.PageReponse;
import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class AdminAuditControllerTest {

  private static final Instant DATE = Instant.parse("2026-12-13T10:00:00Z");

  private final List<FiltreAudit> filtresRecus = new ArrayList<>();

  private final Audit audit =
      new Audit() {
        @Override
        public void enregistrer(EvenementAudit evenement) {
          throw new UnsupportedOperationException();
        }

        @Override
        public PageResultat<EvenementAudit> rechercher(FiltreAudit filtre, PageRequete page) {
          filtresRecus.add(filtre);
          return new PageResultat<>(
              List.of(
                  EvenementAudit.nouveau(
                      new Acteur(1L, "198.51.100.7"),
                      ActionAudit.MISSION_ANNULEE,
                      9L,
                      "doublon",
                      DATE)),
              1);
        }

        @Override
        public int oublierAdressesIp(Instant limite) {
          throw new UnsupportedOperationException();
        }
      };

  private final AdminAuditController controller =
      new AdminAuditController(new JournalAuditService(audit));

  @Test
  void transmet_tous_les_filtres_et_convertit_les_lignes() {
    PageReponse<EvenementAuditReponse> page =
        controller.consulter(
            ActionAudit.MISSION_ANNULEE, 1L, CibleAudit.MISSION, 9L, DATE, DATE, 0, 20);

    assertEquals(
        new FiltreAudit(ActionAudit.MISSION_ANNULEE, 1L, CibleAudit.MISSION, 9L, DATE, DATE),
        filtresRecus.getFirst());
    EvenementAuditReponse ligne = page.elements().getFirst();
    assertEquals(CibleAudit.MISSION, ligne.cible());
    assertEquals("198.51.100.7", ligne.adresseIp());
    assertEquals("doublon", ligne.detail());
  }

  @Test
  void refuse_une_page_trop_grande_ou_une_periode_inversee() {
    assertThrows(
        RegleMetierException.class,
        () -> controller.consulter(null, null, null, null, null, null, 0, 51));
    assertThrows(
        RegleMetierException.class,
        () -> controller.consulter(null, null, null, null, DATE, DATE.minusSeconds(1), 0, 20));
  }

  @Test
  void la_ligne_du_journal_a_exactement_ces_champs() {
    assertEquals(
        List.of("id", "acteurId", "action", "cible", "cibleId", "detail", "adresseIp", "creeLe"),
        Arrays.stream(EvenementAuditReponse.class.getRecordComponents())
            .map(RecordComponent::getName)
            .toList());
  }
}
