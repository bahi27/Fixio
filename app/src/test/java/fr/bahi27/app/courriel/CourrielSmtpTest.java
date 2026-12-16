package fr.bahi27.app.courriel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.bahi27.domain.common.MessageCourriel;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;

class CourrielSmtpTest {

  private static MimeMessage envoyer(String corps) throws Exception {
    JavaMailSender serveur = mock(JavaMailSender.class);
    MimeMessage email = new MimeMessage((Session) null);
    when(serveur.createMimeMessage()).thenReturn(email);
    try (CourrielSmtp courriel = new CourrielSmtp(serveur, "Essai", "bonjour@exemple.fr")) {
      courriel.envoyerMaintenant(new MessageCourriel("a@exemple.fr", "Sujet", corps));
    }
    verify(serveur).send(email);
    email.saveChanges();
    return email;
  }

  private static String brut(MimeMessage email) throws Exception {
    ByteArrayOutputStream sortie = new ByteArrayOutputStream();
    email.writeTo(sortie);
    return sortie.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
  }

  @Test
  void un_email_porte_le_nom_de_l_application_en_expediteur_dans_le_sujet_et_en_signature()
      throws Exception {
    MimeMessage email = envoyer("Corps\n");

    assertThat(((InternetAddress) email.getFrom()[0]).getPersonal()).isEqualTo("Essai");
    assertThat(((InternetAddress) email.getFrom()[0]).getAddress()).isEqualTo("bonjour@exemple.fr");
    assertThat(email.getSubject()).isEqualTo("Sujet | Essai");
    assertThat(brut(email)).contains("Corps\n\n-- \nEssai\n");
  }

  @Test
  void la_version_html_porte_le_nom_en_texte_sans_aucune_image() throws Exception {
    String brut = brut(envoyer("Corps\n"));

    assertThat(brut)
        .contains("text/plain", "text/html", "<span style=\"color:#C2410C\">Essai</span></div>");
    assertThat(brut).doesNotContain("<img", "url(", "<link");
  }

  @Test
  void le_dernier_mot_du_nom_prend_la_couleur_de_la_marque() {
    assertThat(MiseEnPageCourriel.html("Coup de Pro", "Bonjour"))
        .contains("Coup de <span style=\"color:#C2410C\">Pro</span></div>");
  }

  @Test
  void le_html_rend_les_liens_cliquables_et_echappe_tout_le_reste() {
    String html = MiseEnPageCourriel.html("Essai", "<b>gras</b>\nhttps://site/lien?a=1&b=2");

    assertThat(html).contains("&lt;b&gt;gras&lt;/b&gt;<br>").doesNotContain("<b>");
    assertThat(html).contains("<a href=\"https://site/lien?a=1&amp;b=2\"");
  }
}
