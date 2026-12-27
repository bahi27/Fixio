package fr.bahi27.application.mission;

import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.notification.NotificationService;
import fr.bahi27.application.request.Attribution;
import fr.bahi27.application.request.AttributionService;
import fr.bahi27.application.user.ContactUtilisateur;
import fr.bahi27.application.user.ProfilService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.mission.MissionRepository;
import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.domain.notification.TypeNotification;
import java.time.Instant;
import java.util.function.BiConsumer;

/**
 * Missions de l'artisan connecte : celles de ses offres acceptees. Le statut VERIFIE n'est pas
 * exige : un artisan qui le perd doit pouvoir finir ou annuler, sinon le client resterait bloque.
 */
public class MissionArtisanService {

  private final MissionRepository missionRepository;
  private final AttributionService attributionService;
  private final ProfilArtisanService profilArtisanService;
  private final ProfilService profilService;
  private final Transaction transaction;
  private final NotificationService notifications;
  private final ReglesPaiement reglesPaiement;

  public MissionArtisanService(
      MissionRepository missionRepository,
      AttributionService attributionService,
      ProfilArtisanService profilArtisanService,
      ProfilService profilService,
      Transaction transaction,
      NotificationService notifications,
      ReglesPaiement reglesPaiement) {
    this.missionRepository = missionRepository;
    this.attributionService = attributionService;
    this.profilArtisanService = profilArtisanService;
    this.profilService = profilService;
    this.transaction = transaction;
    this.notifications = notifications;
    this.reglesPaiement = reglesPaiement;
  }

  /** statut nul : toutes ses missions. */
  public PageResultat<Mission> listerSiennes(
      Long utilisateurId, StatutMission statut, PageRequete page) {
    return missionRepository.trouverParUtilisateur(utilisateurId, statut, page);
  }

  /** Les coordonnees du client ne sont lues que tant que la mission peut encore evoluer. */
  public MissionPourArtisan consulterSienne(Long utilisateurId, Long missionId) {
    MissionAttribuee sienne = trouverSienne(utilisateurId, missionId);
    Attribution attribution = sienne.attribution();
    ContactUtilisateur contact =
        sienne.mission().estActive()
            ? profilService.consulterContact(attribution.clientId())
            : new ContactUtilisateur(null, null);
    return new MissionPourArtisan(
        sienne.mission(),
        attribution.demandeId(),
        attribution.titreDemande(),
        contact.prenom(),
        contact.telephone());
  }

  public Mission planifier(Long utilisateurId, Long missionId, Instant date) {
    return agir(
        utilisateurId,
        missionId,
        TypeNotification.MISSION_PLANIFIEE,
        (sienne, maintenant) -> sienne.mission().planifier(date, maintenant));
  }

  /** Avec un prestataire de paiement, la mission doit etre payee avant de commencer. */
  public Mission demarrer(Long utilisateurId, Long missionId) {
    return agir(
        utilisateurId,
        missionId,
        TypeNotification.MISSION_DEMARREE,
        (sienne, maintenant) -> {
          reglesPaiement.avantDemarrage(missionId);
          sienne.mission().demarrer(maintenant);
        });
  }

  /** La demande passe TERMINEE dans la meme transaction. */
  public Mission terminer(Long utilisateurId, Long missionId) {
    return agir(
        utilisateurId,
        missionId,
        TypeNotification.MISSION_TERMINEE,
        (sienne, maintenant) -> {
          sienne.mission().terminer(maintenant);
          attributionService.terminerDemande(sienne.attribution().demandeId(), maintenant);
        });
  }

  /**
   * La demande passe ANNULEE dans la meme transaction, sans etre rouverte ; le client rembourse.
   */
  public Mission annuler(Long utilisateurId, Long missionId) {
    Mission annulee = annulerSienne(utilisateurId, missionId);
    reglesPaiement.apresAnnulation(missionId);
    return annulee;
  }

  private Mission annulerSienne(Long utilisateurId, Long missionId) {
    return agir(
        utilisateurId,
        missionId,
        TypeNotification.MISSION_ANNULEE,
        (sienne, maintenant) -> {
          sienne.mission().annuler(maintenant);
          attributionService.annulerDemande(sienne.attribution().demandeId(), maintenant);
        });
  }

  /** Paiement direct : l'artisan dit s'il a recu l'argent. Le client n'est pas notifie. */
  public Mission declarerPaiementRecu(Long utilisateurId, Long missionId, boolean recu) {
    return transaction.executer(
        () -> {
          Mission mission = trouverSienne(utilisateurId, missionId).mission();
          mission.declarerPaiementRecu(recu, Instant.now());
          return missionRepository.sauvegarder(mission);
        });
  }

  /** Une action de l'artisan, en une transaction ; le client est prevenu apres. */
  private Mission agir(
      Long utilisateurId,
      Long missionId,
      TypeNotification evenement,
      BiConsumer<MissionAttribuee, Instant> action) {
    MissionAttribuee faite =
        transaction.executer(
            () -> {
              MissionAttribuee sienne = trouverSienne(utilisateurId, missionId);
              action.accept(sienne, Instant.now());
              return new MissionAttribuee(
                  missionRepository.sauvegarder(sienne.mission()), sienne.attribution());
            });
    notifications.missionModifiee(faite.attribution().clientId(), evenement, missionId);
    return faite.mission();
  }

  /** Mission absente ou d'un autre artisan : meme reponse, son existence n'est pas revelee. */
  private MissionAttribuee trouverSienne(Long utilisateurId, Long missionId) {
    Mission mission =
        missionRepository.trouverParId(missionId).orElseThrow(MissionArtisanService::introuvable);
    Attribution attribution = attributionService.consulter(mission.getOffreId());
    Long profilId = profilArtisanService.consulterHabilitation(utilisateurId).profilId();
    if (!attribution.artisanId().equals(profilId)) {
      throw introuvable();
    }
    return new MissionAttribuee(mission, attribution);
  }

  private static RessourceIntrouvableException introuvable() {
    return new RessourceIntrouvableException("Mission introuvable");
  }
}
