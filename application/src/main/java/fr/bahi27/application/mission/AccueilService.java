package fr.bahi27.application.mission;

import fr.bahi27.application.catalog.HabilitationArtisan;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.request.DemandeArtisanService;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.mission.MissionRepository;
import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.DemandeRepository;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.OffreRepository;
import fr.bahi27.domain.request.StatutOffre;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Ecran d'accueil d'un client ou d'un artisan, en un seul appel. Chaque table est lue une fois pour
 * tout l'ecran (demandes, offres, missions, profils), jamais une fois par ligne.
 */
public class AccueilService {

  static final int NOMBRE_DEMANDES = 20;
  static final int NOMBRE_RENDEZ_VOUS = 20;
  static final int NOMBRE_NOUVELLES_DEMANDES = 5;

  private final DemandeRepository demandes;
  private final OffreRepository offres;
  private final MissionRepository missions;
  private final ProfilArtisanRepository profils;
  private final ProfilArtisanService profilArtisanService;
  private final DemandeArtisanService demandeArtisanService;
  private final Transaction transaction;

  public AccueilService(
      DemandeRepository demandes,
      OffreRepository offres,
      MissionRepository missions,
      ProfilArtisanRepository profils,
      ProfilArtisanService profilArtisanService,
      DemandeArtisanService demandeArtisanService,
      Transaction transaction) {
    this.demandes = demandes;
    this.offres = offres;
    this.missions = missions;
    this.profils = profils;
    this.profilArtisanService = profilArtisanService;
    this.demandeArtisanService = demandeArtisanService;
    this.transaction = transaction;
  }

  /** Ses demandes les plus recentes avec leur etat, et son prochain rendez-vous date. */
  public AccueilClient pourClient(Long clientId) {
    return transaction.executer(
        () -> {
          List<Demande> siennes =
              demandes.trouverParClient(clientId, new PageRequete(0, NOMBRE_DEMANDES)).elements();
          List<Offre> leursOffres = offres.trouverParDemandes(ids(siennes, Demande::getId));
          List<Mission> leursMissions = missions.trouverParOffres(ids(acceptees(leursOffres)));
          Map<Long, ProfilArtisan> artisans = profilsDe(leursOffres);
          List<LigneDemande> lignes =
              siennes.stream()
                  .map(d -> LigneDemande.depuis(d, leursOffres, leursMissions, artisans))
                  .toList();
          return new AccueilClient(lignes, prochainRendezVous(clientId));
        });
  }

  /** Ses rendez-vous a venir, et les dernieres demandes de ses metiers s'il est verifie. */
  public AccueilArtisan pourArtisan(Long utilisateurId) {
    return transaction.executer(
        () -> {
          HabilitationArtisan habilitation =
              profilArtisanService.consulterHabilitation(utilisateurId);
          List<Demande> nouvelles =
              habilitation.verifie()
                  ? demandeArtisanService
                      .listerPubliees(utilisateurId, new PageRequete(0, NOMBRE_NOUVELLES_DEMANDES))
                      .elements()
                  : List.of();
          return new AccueilArtisan(
              rendezVous(utilisateurId),
              nouvelles,
              habilitation.verifie(),
              !habilitation.specialiteIds().isEmpty());
        });
  }

  private RendezVous prochainRendezVous(Long clientId) {
    return rendezVous(clientId).stream()
        .filter(r -> r.mission().getDatePlanifiee() != null)
        .findFirst()
        .orElse(null);
  }

  /** Missions planifiees, les plus proches d'abord ; celles sans date a la fin. Passees exclues. */
  private List<RendezVous> rendezVous(Long utilisateurId) {
    List<Mission> planifiees =
        missions
            .trouverParUtilisateur(
                utilisateurId, StatutMission.PLANIFIEE, new PageRequete(0, NOMBRE_RENDEZ_VOUS))
            .elements();
    List<Offre> leursOffres = offres.trouverParIds(ids(planifiees, Mission::getOffreId));
    Map<Long, Demande> leursDemandes =
        parId(demandes.trouverParIds(ids(leursOffres, Offre::getDemandeId)), Demande::getId);
    Map<Long, ProfilArtisan> artisans = profilsDe(leursOffres);
    Instant maintenant = Instant.now();
    return planifiees.stream()
        .filter(m -> m.getDatePlanifiee() == null || m.getDatePlanifiee().isAfter(maintenant))
        .map(m -> RendezVous.depuis(m, leursOffres, leursDemandes, artisans))
        .sorted(RendezVous.PLUS_PROCHE_D_ABORD)
        .toList();
  }

  private Map<Long, ProfilArtisan> profilsDe(List<Offre> leursOffres) {
    return parId(
        profils.trouverParIds(ids(leursOffres, Offre::getArtisanId)), ProfilArtisan::getId);
  }

  private static List<Offre> acceptees(List<Offre> leursOffres) {
    return leursOffres.stream().filter(o -> o.getStatut() == StatutOffre.ACCEPTEE).toList();
  }

  private static List<Long> ids(List<Offre> leursOffres) {
    return ids(leursOffres, Offre::getId);
  }

  private static <T> List<Long> ids(Collection<T> elements, Function<T, Long> id) {
    return elements.stream().map(id).distinct().toList();
  }

  private static <T> Map<Long, T> parId(List<T> elements, Function<T, Long> id) {
    return elements.stream().collect(Collectors.toMap(id, Function.identity(), (a, b) -> a));
  }

  static Comparator<Instant> datesNullesALaFin() {
    return Comparator.nullsLast(Comparator.naturalOrder());
  }
}
