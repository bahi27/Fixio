package fr.bahi27.web.mission;

import fr.bahi27.application.mission.MissionClientService;
import fr.bahi27.application.mission.MissionPourClient;
import fr.bahi27.application.mission.PhotosMissionService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Missions du client connecte : role CLIENT, celles de ses demandes seulement. */
@RestController
@RequestMapping("/api/clients/moi/missions")
public class MissionClientController {

  private final MissionClientService missionClientService;
  private final PhotosMissionService photos;

  public MissionClientController(
      MissionClientService missionClientService, PhotosMissionService photos) {
    this.missionClientService = missionClientService;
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
        missionClientService.listerSiennes(clientId(requete), statut, pageRequete),
        pageRequete,
        MissionReponse::depuis);
  }

  @GetMapping("/{missionId}")
  public MissionClientDetailReponse consulter(
      HttpServletRequest requete, @PathVariable Long missionId) {
    MissionPourClient detail = missionClientService.consulterSienne(clientId(requete), missionId);
    return MissionClientDetailReponse.depuis(
        detail, photos.versionDeLArtisan(detail.mission()).orElse(null));
  }

  @PostMapping("/{missionId}/annulation")
  public MissionReponse annuler(HttpServletRequest requete, @PathVariable Long missionId) {
    return MissionReponse.depuis(missionClientService.annuler(clientId(requete), missionId));
  }

  /** Paiement direct : « J'ai payé ». */
  @PutMapping("/{missionId}/paiement-envoye")
  public MissionReponse declarerPaiementEnvoye(
      HttpServletRequest requete, @PathVariable Long missionId) {
    return MissionReponse.depuis(
        missionClientService.declarerPaiementEnvoye(clientId(requete), missionId, true));
  }

  @DeleteMapping("/{missionId}/paiement-envoye")
  public MissionReponse annulerPaiementEnvoye(
      HttpServletRequest requete, @PathVariable Long missionId) {
    return MissionReponse.depuis(
        missionClientService.declarerPaiementEnvoye(clientId(requete), missionId, false));
  }

  private Long clientId(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
