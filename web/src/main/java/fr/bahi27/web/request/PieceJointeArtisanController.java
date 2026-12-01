package fr.bahi27.web.request;

import fr.bahi27.application.request.PieceJointeService;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Photos d'une demande vues par un artisan : role ARTISAN, et seulement s'il y est autorise
 * (verifie et de la specialite tant qu'elle est publiee, puis artisan retenu). Sinon 404.
 */
@RestController
@RequestMapping("/api/artisans/moi/demandes/{demandeId}/pieces-jointes")
public class PieceJointeArtisanController {

  private final PieceJointeService pieceJointeService;

  public PieceJointeArtisanController(PieceJointeService pieceJointeService) {
    this.pieceJointeService = pieceJointeService;
  }

  @GetMapping("/{pieceId}/contenu")
  public ResponseEntity<InputStreamResource> telecharger(
      HttpServletRequest requete, @PathVariable Long demandeId, @PathVariable Long pieceId) {
    Long artisanId = UtilisateurCourant.depuis(requete).getId();
    return ReponseFichier.depuis(
        pieceJointeService.telechargerPourArtisan(artisanId, demandeId, pieceId));
  }
}
