package fr.bahi27.web.mission;

import fr.bahi27.application.mission.MissionArtisanService;
import fr.bahi27.application.mission.MissionPourArtisan;
import fr.bahi27.application.mission.PhotosMissionService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import fr.bahi27.web.common.Telechargement;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Missions de l'artisan connecte : role ARTISAN, celles de ses offres acceptees seulement. */
@RestController
@RequestMapping("/api/artisans/moi/missions")
public class MissionArtisanController {

  private final MissionArtisanService missionArtisanService;
  private final PhotosMissionService photos;

  public MissionArtisanController(
      MissionArtisanService missionArtisanService, PhotosMissionService photos) {
    this.missionArtisanService = missionArtisanService;
    this.photos = photos;
  }

  @GetMapping
  public PageReponse<MissionReponse> lister(
      HttpServletRequest requete,
      @RequestParam(required = false) StatutMission statut,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        missionArtisanService.listerSiennes(artisanId(requete), statut, pageRequete),
        pageRequete,
        MissionReponse::depuis);
  }

  @GetMapping("/{missionId}")
  public MissionArtisanDetailReponse consulter(
      HttpServletRequest requete, @PathVariable Long missionId) {
    MissionPourArtisan detail =
        missionArtisanService.consulterSienne(artisanId(requete), missionId);
    return MissionArtisanDetailReponse.depuis(
        detail, photos.versionDuClient(detail.mission()).orElse(null));
  }

  /** Photo du client de la mission. */
  @GetMapping("/{missionId}/photo")
  public ResponseEntity<InputStreamResource> photo(
      HttpServletRequest requete, @PathVariable Long missionId) {
    return Telechargement.prive(photos.lireCelleDuClient(artisanId(requete), missionId));
  }

  @PutMapping("/{missionId}/planification")
  public MissionReponse planifier(
      HttpServletRequest requete,
      @PathVariable Long missionId,
      @Valid @RequestBody PlanificationRequete corps) {
    return MissionReponse.depuis(
        missionArtisanService.planifier(artisanId(requete), missionId, corps.datePlanifiee()));
  }

  @PostMapping("/{missionId}/demarrage")
  public MissionReponse demarrer(HttpServletRequest requete, @PathVariable Long missionId) {
    return MissionReponse.depuis(missionArtisanService.demarrer(artisanId(requete), missionId));
  }

  @PostMapping("/{missionId}/fin")
  public MissionReponse terminer(HttpServletRequest requete, @PathVariable Long missionId) {
    return MissionReponse.depuis(missionArtisanService.terminer(artisanId(requete), missionId));
  }

  @PostMapping("/{missionId}/annulation")
  public MissionReponse annuler(HttpServletRequest requete, @PathVariable Long missionId) {
    return MissionReponse.depuis(missionArtisanService.annuler(artisanId(requete), missionId));
  }

  /** Paiement direct : « Paiement reçu ». */
  @PutMapping("/{missionId}/paiement-recu")
  public MissionReponse declarerPaiementRecu(
      HttpServletRequest requete, @PathVariable Long missionId) {
    return MissionReponse.depuis(
        missionArtisanService.declarerPaiementRecu(artisanId(requete), missionId, true));
  }

  @DeleteMapping("/{missionId}/paiement-recu")
  public MissionReponse annulerPaiementRecu(
      HttpServletRequest requete, @PathVariable Long missionId) {
    return MissionReponse.depuis(
        missionArtisanService.declarerPaiementRecu(artisanId(requete), missionId, false));
  }

  private Long artisanId(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
