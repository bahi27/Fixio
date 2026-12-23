package fr.bahi27.web.payment;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.application.payment.SuiviPaiement;
import fr.bahi27.domain.payment.Commission;
import fr.bahi27.domain.payment.CompteVersement;
import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.StatutPaiement;
import fr.bahi27.domain.payment.StatutTransfert;
import fr.bahi27.domain.payment.TransfertArtisan;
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
                PaiementDeLaMissionReponse.depuis(
                    true, new SuiviPaiement(paiement, StatutTransfert.EFFECTUE, true)));

    assertThat(json)
        .contains("\"statut\":\"PAYE\"", "\"montantCentimes\":12000", "\"enLigne\":true")
        .contains("\"versement\":\"EFFECTUE\"", "\"compteArtisanActif\":true")
        .doesNotContain("cs_secret", "pi_secret", "777", "888");
  }

  @Test
  void le_paiement_en_trop_vu_par_l_administration_n_a_que_ces_champs() {
    assertThat(noms(PaiementEnTropReponse.class))
        .containsExactly(
            "id",
            "paiementId",
            "paiementExterne",
            "montantCentimes",
            "devise",
            "motif",
            "statut",
            "tentatives",
            "creeLe",
            "rembourseLe");
  }

  @Test
  void le_suivi_vu_par_les_deux_participants_n_a_que_ces_champs() {
    assertThat(noms(PaiementDeLaMissionReponse.class))
        .containsExactly("enLigne", "paiement", "versement", "compteArtisanActif");
    assertThat(PaiementDeLaMissionReponse.depuis(false, new SuiviPaiement(null, null, false)))
        .isEqualTo(new PaiementDeLaMissionReponse(false, null, null, false));
  }

  @Test
  void l_artisan_voit_ses_montants_et_son_etat_sans_reference_du_prestataire() {
    assertThat(noms(VersementReponse.class))
        .containsExactly(
            "missionId",
            "montantBrutCentimes",
            "commissionCentimes",
            "montantNetCentimes",
            "statut",
            "creeLe",
            "clotureLe");
    assertThat(noms(CompteVersementReponse.class)).containsExactly("enLigne", "etat", "etatLe");
    TransfertArtisan transfert = transfertEffectue();
    CompteVersement compte = CompteVersement.ouvrir(888L, "acct_secret", MAINTENANT);

    String json =
        JsonMapper.builder()
            .build()
            .writeValueAsString(
                List.of(
                    VersementReponse.depuis(transfert),
                    CompteVersementReponse.depuis(true, compte)));

    assertThat(json)
        .contains("\"montantNetCentimes\":10800", "\"commissionCentimes\":1200")
        .contains("\"etat\":\"EN_ATTENTE\"")
        .doesNotContain("tr_secret", "acct_secret", "888", "\"paiementId\"");
    assertThat(CompteVersementReponse.depuis(false, null))
        .isEqualTo(new CompteVersementReponse(false, null, null));
  }

  @Test
  void l_administration_voit_les_references_pour_retrouver_le_transfert() {
    VersementAdminReponse admin = VersementAdminReponse.depuis(transfertEffectue());
    assertThat(admin.transfertExterne()).isEqualTo("tr_secret");
    assertThat(admin.montantNetCentimes()).isEqualTo(10_800);
    assertThat(
            CompteVersementAdminReponse.depuis(CompteVersement.ouvrir(8L, "acct_1", MAINTENANT))
                .compteExterne())
        .isEqualTo("acct_1");
  }

  private static TransfertArtisan transfertEffectue() {
    PaiementMission paiement =
        new PaiementMission(
            new PaiementMission.Reference(3L, 4L, 777L, 888L, 12_000),
            StatutPaiement.LIBERE,
            new PaiementMission.Externe("cs_secret", "pi_secret"),
            new PaiementMission.Dates(MAINTENANT, MAINTENANT, null, MAINTENANT));
    TransfertArtisan transfert =
        TransfertArtisan.preparer(paiement, new Commission(10), MAINTENANT);
    transfert.reserver(MAINTENANT);
    transfert.reussir("tr_secret", MAINTENANT);
    return transfert;
  }

  private static List<String> noms(Class<? extends Record> type) {
    return Arrays.stream(type.getRecordComponents()).map(RecordComponent::getName).toList();
  }
}
