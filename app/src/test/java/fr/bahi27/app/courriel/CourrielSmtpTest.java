package fr.bahi27.app.courriel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import fr.bahi27.domain.common.MessageCourriel;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class CourrielSmtpTest {

  @Test
  void un_email_porte_le_nom_de_l_application_en_expediteur_et_en_signature() throws Exception {
    JavaMailSender serveur = mock(JavaMailSender.class);
    ArgumentCaptor<SimpleMailMessage> envoi = forClass(SimpleMailMessage.class);

    try (CourrielSmtp courriel = new CourrielSmtp(serveur, "Essai", "bonjour@exemple.fr")) {
      courriel.envoyerMaintenant(new MessageCourriel("a@exemple.fr", "Sujet", "Corps\n"));
    }

    verify(serveur).send(envoi.capture());
    assertThat(envoi.getValue().getFrom()).isEqualTo("Essai <bonjour@exemple.fr>");
    assertThat(envoi.getValue().getText()).isEqualTo("Corps\n\n-- \nEssai\n");
  }
}
