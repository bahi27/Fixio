package fr.bahi27.web.mission;

import fr.bahi27.application.mission.AdministrationMissionService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.mission.FiltreMissions;
import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.web.common.ActeurCourant;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Missions vues par l'ADMIN : liste et annulation avec motif. */
@RestController
@RequestMapping("/api/admin/missions")
public class AdminMissionController {

  private final AdministrationMissionService service;

  public AdminMissionController(AdministrationMissionService service) {
    this.service = service;
  }

  @GetMapping
  public PageReponse<MissionReponse> lister(
      @RequestParam(required = false) StatutMission statut,
      @RequestParam(required = false) Long offreId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        service.lister(new FiltreMissions(statut, offreId), pageRequete),
        pageRequete,
        MissionReponse::depuis);
  }

  @PostMapping("/{missionId}/annulation")
  public MissionReponse annuler(
      HttpServletRequest requete,
      @PathVariable Long missionId,
      @Valid @RequestBody AnnulationMissionRequete corps) {
    return MissionReponse.depuis(
        service.annuler(ActeurCourant.depuis(requete), missionId, corps.motif()));
  }
}
