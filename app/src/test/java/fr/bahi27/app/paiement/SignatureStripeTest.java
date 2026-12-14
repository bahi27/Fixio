package fr.bahi27.app.paiement;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class SignatureStripeTest {

  private static final Instant MAINTENANT = Instant.parse("2030-01-01T10:00:00Z");
  private static final String CORPS = "{\"id\":\"evt_1\"}";
  private final SignatureStripe signature = new SignatureStripe("whsec_test");

  @Test
  void une_signature_calculee_avec_le_secret_est_acceptee_meme_parmi_d_autres() {
    String entete = signature.signerEntete(CORPS, MAINTENANT);
    assertThatCode(() -> signature.verifier(CORPS, entete, MAINTENANT.plusSeconds(299)))
        .doesNotThrowAnyException();
    String plusieurs = entete.replace(",v1=", ",v1=00ff,v0=abc,v1=");
    assertThatCode(() -> signature.verifier(CORPS, plusieurs, MAINTENANT))
        .doesNotThrowAnyException();
  }

  @Test
  void un_autre_secret_un_corps_modifie_ou_un_horodatage_ancien_sont_refuses() {
    String entete = signature.signerEntete(CORPS, MAINTENANT);
    String autreSecret = new SignatureStripe("whsec_autre").signerEntete(CORPS, MAINTENANT);

    refuse(CORPS, autreSecret, MAINTENANT);
    refuse(CORPS.replace("1", "2"), entete, MAINTENANT);
    refuse(CORPS, entete, MAINTENANT.plusSeconds(301));
    refuse(CORPS, entete, MAINTENANT.minusSeconds(301));
  }

  @Test
  void un_en_tete_absent_ou_illisible_est_refuse() {
    refuse(CORPS, null, MAINTENANT);
    refuse(null, "t=1,v1=00", MAINTENANT);
    refuse(CORPS, "v1=00", MAINTENANT);
    refuse(CORPS, "t=abc,v1=00", MAINTENANT);
    refuse(CORPS, "t=" + MAINTENANT.getEpochSecond() + ",v1=zz", MAINTENANT);
    refuse(CORPS, "t=" + MAINTENANT.getEpochSecond(), MAINTENANT);
  }

  private void refuse(String corps, String entete, Instant maintenant) {
    assertThatThrownBy(() -> signature.verifier(corps, entete, maintenant))
        .isInstanceOf(RegleMetierException.class)
        .hasMessage(SignatureStripe.INVALIDE);
  }
}
