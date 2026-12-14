package fr.bahi27.application.review;

import fr.bahi27.application.mission.Participation;
import fr.bahi27.application.mission.ParticipationMission;
import fr.bahi27.application.notification.NotificationService;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.domain.review.Avis;
import fr.bahi27.domain.review.AvisRepository;
import fr.bahi27.domain.review.NoteArtisan;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Avis du client sur l'artisan d'une mission terminee, et notes du profil artisan, recalculees dans
 * la meme transaction que l'avis.
 */
public class AvisService {

  static final String MISSION_NON_TERMINEE = "Un avis se donne une fois la mission terminee";

  private final AvisRepository avisRepository;
  private final ProfilArtisanRepository profilArtisanRepository;
  private final ParticipationMission participationMission;
  private final Transaction transaction;
  private final NotificationService notifications;

  public AvisService(
      AvisRepository avisRepository,
      ProfilArtisanRepository profilArtisanRepository,
      ParticipationMission participationMission,
      Transaction transaction,
      NotificationService notifications) {
    this.avisRepository = avisRepository;
    this.profilArtisanRepository = profilArtisanRepository;
    this.participationMission = participationMission;
    this.transaction = transaction;
    this.notifications = notifications;
  }

  /** L'artisan est prevenu apres la transaction. */
  public Avis deposer(Long clientId, Long missionId, int note, String commentaire) {
    Avis avis =
        transaction.executer(
            () -> {
              Participation participation = participationMission.duClient(clientId, missionId);
              if (participation.mission().getStatut() != StatutMission.TERMINEE) {
                throw new RegleMetierException(MISSION_NON_TERMINEE);
              }
              return enregistrer(participation, note, commentaire);
            });
    notifications.nouvelAvis(avis.getProfilArtisanId(), avis.getId());
    return avis;
  }

  private Avis enregistrer(Participation participation, int note, String commentaire) {
    Instant maintenant = Instant.now();
    Long profilId = participation.profilArtisanId();
    Avis avis =
        Avis.deposer(
            participation.mission().getId(),
            profilId,
            participation.clientId(),
            note,
            commentaire,
            maintenant);
    Avis enregistre = avisRepository.sauvegarder(avis);
    recalculerNotes(profilId, maintenant);
    return enregistre;
  }

  /** L'avis du client sur sa mission, s'il l'a deja donne. */
  public Optional<Avis> consulterSien(Long clientId, Long missionId) {
    return transaction.executer(
        () -> {
          participationMission.duClient(clientId, missionId);
          return avisRepository.trouverParMission(missionId);
        });
  }

  /** Avis visibles recus par l'artisan connecte ; sans profil, aucun avis. */
  public PageResultat<Avis> listerRecus(Long utilisateurId, PageRequete page) {
    return transaction.executer(
        () ->
            profilArtisanRepository
                .trouverParUtilisateur(utilisateurId)
                .map(profil -> avisRepository.trouverVisiblesParArtisan(profil.getId(), page))
                .orElseGet(() -> new PageResultat<>(List.of(), 0)));
  }

  /** Moyenne et nombre des avis visibles, reportes sur le profil (offres, recherche). */
  void recalculerNotes(Long profilArtisanId, Instant maintenant) {
    NoteArtisan note = avisRepository.noteDe(profilArtisanId);
    ProfilArtisan profil = profilArtisanRepository.trouverParId(profilArtisanId).orElseThrow();
    profil.mettreAJourNotes(note.moyenne(), note.nombre(), maintenant);
    profilArtisanRepository.sauvegarder(profil);
  }
}
