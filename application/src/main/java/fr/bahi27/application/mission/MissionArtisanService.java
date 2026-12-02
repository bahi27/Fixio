package fr.bahi27.application.mission;

import fr.bahi27.application.catalog.ProfilArtisanService;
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
import java.time.Instant;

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

  public MissionArtisanService(
      MissionRepository missionRepository,
      AttributionService attributionService,
      ProfilArtisanService profilArtisanService,
      ProfilService profilService,
      Transaction transaction) {
    this.missionRepository = missionRepository;
    this.attributionService = attributionService;
    this.profilArtisanService = profilArtisanService;
    this.profilService = profilService;
    this.transaction = transaction;
  }

  public PageResultat<Mission> listerSiennes(Long utilisateurId, PageRequete page) {
    return missionRepository.trouverParUtilisateur(utilisateurId, page);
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
    return transaction.executer(
        () -> {
          Mission mission = trouverSienne(utilisateurId, missionId).mission();
          mission.planifier(date, Instant.now());
          return missionRepository.sauvegarder(mission);
        });
  }

  public Mission demarrer(Long utilisateurId, Long missionId) {
    return transaction.executer(
        () -> {
          Mission mission = trouverSienne(utilisateurId, missionId).mission();
          mission.demarrer(Instant.now());
          return missionRepository.sauvegarder(mission);
        });
  }

  /** La demande passe TERMINEE dans la meme transaction. */
  public Mission terminer(Long utilisateurId, Long missionId) {
    return transaction.executer(
        () -> {
          MissionAttribuee sienne = trouverSienne(utilisateurId, missionId);
          Instant maintenant = Instant.now();
          sienne.mission().terminer(maintenant);
          Mission terminee = missionRepository.sauvegarder(sienne.mission());
          attributionService.terminerDemande(sienne.attribution().demandeId(), maintenant);
          return terminee;
        });
  }

  /** La demande passe ANNULEE dans la meme transaction, sans etre rouverte. */
  public Mission annuler(Long utilisateurId, Long missionId) {
    return transaction.executer(
        () -> {
          MissionAttribuee sienne = trouverSienne(utilisateurId, missionId);
          Instant maintenant = Instant.now();
          sienne.mission().annuler(maintenant);
          Mission annulee = missionRepository.sauvegarder(sienne.mission());
          attributionService.annulerDemande(sienne.attribution().demandeId(), maintenant);
          return annulee;
        });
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
