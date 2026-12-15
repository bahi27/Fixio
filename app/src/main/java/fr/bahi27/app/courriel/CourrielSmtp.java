package fr.bahi27.app.courriel;

import fr.bahi27.domain.common.Courriel;
import fr.bahi27.domain.common.MessageCourriel;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

/**
 * Envoi SMTP en tache de fond : la reponse HTTP n'attend jamais le serveur de mail (meme duree que
 * l'adresse existe ou non) et une panne n'echoue jamais le cas d'usage. Les journaux ne contiennent
 * ni l'adresse ni le corps (qui porte le lien a usage unique).
 */
public class CourrielSmtp implements Courriel, AutoCloseable {

  private static final Logger LOG = LoggerFactory.getLogger(CourrielSmtp.class);
  static final int FILE_MAX = 200;

  private final JavaMailSender expediteurSmtp;
  private final String nomApplication;
  private final String adresseExpediteur;
  private final ThreadPoolExecutor envois =
      new ThreadPoolExecutor(
          1, 1, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(FILE_MAX), CourrielSmtp::fil);

  public CourrielSmtp(
      JavaMailSender expediteurSmtp, String nomApplication, String adresseExpediteur) {
    this.expediteurSmtp = expediteurSmtp;
    this.nomApplication = nomApplication;
    this.adresseExpediteur = adresseExpediteur;
  }

  private static Thread fil(Runnable tache) {
    Thread fil = new Thread(tache, "envoi-courriel");
    fil.setDaemon(true);
    return fil;
  }

  @Override
  public void envoyer(MessageCourriel message) {
    try {
      envois.execute(() -> envoyerMaintenant(message));
    } catch (RejectedExecutionException e) {
      LOG.warn("Email abandonne, file d'envoi pleine : {}", message.sujet());
    }
  }

  void envoyerMaintenant(MessageCourriel message) {
    SimpleMailMessage email = new SimpleMailMessage();
    email.setFrom("%s <%s>".formatted(nomApplication, adresseExpediteur));
    email.setTo(message.destinataire());
    email.setSubject(message.sujet());
    email.setText(message.corps() + "\n-- \n" + nomApplication + "\n");
    try {
      expediteurSmtp.send(email);
    } catch (MailException e) {
      LOG.warn("Echec de l'envoi d'un email ({}) : {}", message.sujet(), e.getClass().getName());
    }
  }

  @Override
  public void close() throws InterruptedException {
    envois.shutdown();
    envois.awaitTermination(10, TimeUnit.SECONDS);
  }
}
