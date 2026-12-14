package fr.bahi27.app.configuration;

import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.mission.ParticipationMission;
import fr.bahi27.application.mission.ReglesPaiement;
import fr.bahi27.application.notification.LiensApplication;
import fr.bahi27.application.payment.AdministrationPaiementsService;
import fr.bahi27.application.payment.ReceptionEvenementsPaiement;
import fr.bahi27.application.payment.RemboursementPaiements;
import fr.bahi27.application.payment.SequestreService;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.payment.EvenementPaiementRepository;
import fr.bahi27.domain.payment.Paiement;
import fr.bahi27.domain.payment.PaiementMissionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Sequestre des paiements et regles qu'il impose aux missions. */
@Configuration
public class PaiementServicesConfiguration {

  @Bean
  public SequestreService sequestreService(
      PaiementMissionRepository paiements,
      ParticipationMission participation,
      ProfilArtisanService profils,
      Paiement paiement,
      Transaction transaction,
      LiensApplication liens) {
    return new SequestreService(paiements, participation, profils, paiement, transaction, liens);
  }

  @Bean
  public RemboursementPaiements remboursementPaiements(
      PaiementMissionRepository paiements, Paiement paiement, Transaction transaction) {
    return new RemboursementPaiements(paiements, paiement, transaction);
  }

  @Bean
  public ReceptionEvenementsPaiement receptionEvenementsPaiement(
      PaiementMissionRepository paiements,
      EvenementPaiementRepository evenements,
      Paiement paiement,
      Transaction transaction) {
    return new ReceptionEvenementsPaiement(paiements, evenements, paiement, transaction);
  }

  @Bean
  public AdministrationPaiementsService administrationPaiementsService(
      PaiementMissionRepository paiements,
      RemboursementPaiements remboursements,
      Audit audit,
      Transaction transaction) {
    return new AdministrationPaiementsService(paiements, remboursements, audit, transaction);
  }

  /** Demarrage exige un paiement recu ; annulation rembourse. */
  @Bean
  public ReglesPaiement reglesPaiement(
      SequestreService sequestre, RemboursementPaiements remboursements) {
    return new ReglesPaiement(sequestre::exigerPaye, remboursements::apresAnnulation);
  }
}
