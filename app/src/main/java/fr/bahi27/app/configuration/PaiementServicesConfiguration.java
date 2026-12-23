package fr.bahi27.app.configuration;

import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.mission.ParticipationMission;
import fr.bahi27.application.mission.ReglesPaiement;
import fr.bahi27.application.notification.LiensApplication;
import fr.bahi27.application.payment.AdministrationPaiementsService;
import fr.bahi27.application.payment.CompteVersementService;
import fr.bahi27.application.payment.ConfirmationPaiements;
import fr.bahi27.application.payment.ReceptionEvenementsPaiement;
import fr.bahi27.application.payment.RemboursementPaiements;
import fr.bahi27.application.payment.SequestreService;
import fr.bahi27.application.payment.SessionsPaiement;
import fr.bahi27.application.payment.VersementService;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.payment.Commission;
import fr.bahi27.domain.payment.CompteVersementRepository;
import fr.bahi27.domain.payment.EvenementPaiementRepository;
import fr.bahi27.domain.payment.Paiement;
import fr.bahi27.domain.payment.PaiementEnTropRepository;
import fr.bahi27.domain.payment.PaiementMissionRepository;
import fr.bahi27.domain.payment.TransfertArtisanRepository;
import fr.bahi27.domain.user.UtilisateurRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Sequestre des paiements, versements aux artisans et regles imposees aux missions. */
@Configuration
public class PaiementServicesConfiguration {

  /** Pourcentage entier de 0 a 99 ; hors bornes, le demarrage echoue. */
  @Bean
  public Commission commission(
      @Value("${bahi27.paiement.commission-pourcentage:10}") int pourcentage) {
    return new Commission(pourcentage);
  }

  @Bean
  public VersementService versementService(
      TransfertArtisanRepository transferts,
      CompteVersementRepository comptes,
      PaiementMissionRepository paiements,
      Paiement paiement,
      Commission commission,
      Audit audit,
      Transaction transaction) {
    return new VersementService(
        new VersementService.Depots(transferts, comptes, paiements),
        paiement,
        commission,
        audit,
        transaction);
  }

  @Bean
  public CompteVersementService compteVersementService(
      CompteVersementRepository comptes,
      ProfilArtisanService profils,
      UtilisateurRepository utilisateurs,
      Paiement paiement,
      LiensApplication liens,
      Audit audit,
      Transaction transaction) {
    return new CompteVersementService(
        comptes,
        new CompteVersementService.Artisans(profils, utilisateurs),
        paiement,
        liens,
        audit,
        transaction);
  }

  @Bean
  public ConfirmationPaiements confirmationPaiements(
      PaiementMissionRepository paiements,
      PaiementEnTropRepository enTrop,
      Paiement paiement,
      Transaction transaction,
      Audit audit) {
    return new ConfirmationPaiements(paiements, enTrop, paiement, transaction, audit);
  }

  @Bean
  public SessionsPaiement sessionsPaiement(
      PaiementMissionRepository paiements,
      ParticipationMission participation,
      Paiement paiement,
      Transaction transaction,
      LiensApplication liens,
      ConfirmationPaiements confirmation,
      Audit audit) {
    return new SessionsPaiement(
        paiements, participation, paiement, transaction, liens, confirmation, audit);
  }

  @Bean
  public SequestreService.Versements versementsDuSequestre(
      VersementService versements, CompteVersementService comptes, Audit audit) {
    return new SequestreService.Versements(versements, comptes, audit);
  }

  @Bean
  public SequestreService sequestreService(
      PaiementMissionRepository paiements,
      ParticipationMission participation,
      ProfilArtisanService profils,
      Paiement paiement,
      Transaction transaction,
      SequestreService.Versements versements) {
    return new SequestreService(
        paiements, participation, profils, paiement, transaction, versements);
  }

  @Bean
  public RemboursementPaiements remboursementPaiements(
      PaiementMissionRepository paiements,
      Paiement paiement,
      Transaction transaction,
      Audit audit) {
    return new RemboursementPaiements(paiements, paiement, transaction, audit);
  }

  @Bean
  public ReceptionEvenementsPaiement receptionEvenementsPaiement(
      PaiementMissionRepository paiements,
      EvenementPaiementRepository evenements,
      Paiement paiement,
      Transaction transaction,
      SequestreService.Versements versements,
      ConfirmationPaiements confirmation) {
    return new ReceptionEvenementsPaiement(
        paiements, evenements, paiement, transaction, versements, confirmation);
  }

  @Bean
  public AdministrationPaiementsService administrationPaiementsService(
      PaiementMissionRepository paiements,
      RemboursementPaiements remboursements,
      VersementService versements,
      Audit audit,
      Transaction transaction) {
    return new AdministrationPaiementsService(
        paiements, remboursements, versements, audit, transaction);
  }

  /** Demarrage exige un paiement recu ; annulation rembourse. */
  @Bean
  public ReglesPaiement reglesPaiement(
      SequestreService sequestre, RemboursementPaiements remboursements) {
    return new ReglesPaiement(sequestre::exigerPaye, remboursements::apresAnnulation);
  }
}
