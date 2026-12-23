package fr.bahi27.application.payment;

import fr.bahi27.application.audit.FakeAudit;
import fr.bahi27.application.mission.ReglesPaiement;
import fr.bahi27.application.mission.ScenarioMission;
import fr.bahi27.application.notification.NotificationsDeTest;
import fr.bahi27.domain.payment.Commission;

/** Services du paiement et des versements montes sur des faux, autour d'une mission acceptee. */
public final class MontagePaiement {

  public final ScenarioMission scenario = new ScenarioMission();
  public final FakePaiementMissionRepository paiements = new FakePaiementMissionRepository();
  public final FakeCompteVersementRepository comptes = new FakeCompteVersementRepository();
  public final FakeTransfertArtisanRepository transferts =
      new FakeTransfertArtisanRepository(comptes);
  public final FakePaiement prestataire = new FakePaiement();
  public final FakeAudit audit = new FakeAudit();
  public final FakePaiementEnTropRepository enTrop = new FakePaiementEnTropRepository();
  public final RemboursementPaiements remboursements =
      new RemboursementPaiements(paiements, prestataire, scenario.transaction, audit);
  public final VersementService versements =
      new VersementService(
          new VersementService.Depots(transferts, comptes, paiements),
          prestataire,
          new Commission(10),
          audit,
          scenario.transaction);
  public final CompteVersementService comptesVersement =
      new CompteVersementService(
          comptes,
          new CompteVersementService.Artisans(scenario.profilService, scenario.utilisateurs),
          prestataire,
          NotificationsDeTest.LIENS,
          audit,
          scenario.transaction);
  public final SequestreService.Versements pourSequestre =
      new SequestreService.Versements(versements, comptesVersement, audit);
  public final ConfirmationPaiements confirmation =
      new ConfirmationPaiements(paiements, enTrop, prestataire, scenario.transaction, audit);
  public final ReceptionEvenementsPaiement reception =
      new ReceptionEvenementsPaiement(
          paiements,
          new FakeEvenementPaiementRepository(),
          prestataire,
          scenario.transaction,
          pourSequestre,
          confirmation);
  public final AdministrationPaiementsService administration =
      new AdministrationPaiementsService(
          paiements, remboursements, versements, audit, scenario.transaction);
  public final SequestreService sequestre =
      new SequestreService(
          paiements,
          scenario.participation(),
          scenario.profilService,
          prestataire,
          scenario.transaction,
          pourSequestre);
  public final SessionsPaiement sessions =
      new SessionsPaiement(
          paiements,
          scenario.participation(),
          prestataire,
          scenario.transaction,
          NotificationsDeTest.LIENS,
          confirmation,
          audit);

  /** Tout appel au faux prestataire pendant une transaction fait echouer le test. */
  public MontagePaiement() {
    prestataire.dansUneTransaction = scenario.transaction::enCours;
  }

  public ReglesPaiement regles() {
    return new ReglesPaiement(sequestre::exigerPaye, remboursements::apresAnnulation);
  }
}
