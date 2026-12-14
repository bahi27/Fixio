package fr.bahi27.web.payment;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.domain.payment.PaiementMission;
import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class PaiementReponsesTest {

  private static final Instant MAINTENANT = Instant.parse("2030-01-01T10:00:00Z");

  @Test
  void le_paiement_vu_par_l_artisan_n_a_ni_compte_ni_reference_du_prestataire() {
    assertThat(noms(PaiementReponse.class))
        .containsExactly(
            "missionId", "statut", "montantCentimes", "litige", "creeLe", "payeLe", "clotureLe");
  }

  @Test
  void le_contenu_brut_ne_contient_ni_le_client_ni_les_references() {
    PaiementMission paiement = PaiementMission.demander(4L, 777L, 888L, 12_000, MAINTENANT);
    paiement.ouvrirSession("cs_secret");
    paiement.confirmerPaye("pi_secret", MAINTENANT);

    String json =
        JsonMapper.builder()
            .build()
            .writeValueAsString(
                new PaiementDeLaMissionReponse(true, PaiementReponse.depuis(paiement)));

    assertThat(json)
        .contains("\"statut\":\"PAYE\"", "\"montantCentimes\":12000", "\"enLigne\":true")
        .doesNotContain("cs_secret", "pi_secret", "777", "888");
  }

  private static List<String> noms(Class<? extends Record> type) {
    return Arrays.stream(type.getRecordComponents()).map(RecordComponent::getName).toList();
  }
}
