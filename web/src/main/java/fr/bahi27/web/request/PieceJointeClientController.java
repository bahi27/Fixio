package fr.bahi27.web.request;

import fr.bahi27.application.request.PieceJointeService;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Photos d'une demande du client connecte : role CLIENT, uniquement ses propres demandes. */
@RestController
@RequestMapping("/api/clients/moi/demandes/{demandeId}/pieces-jointes")
public class PieceJointeClientController {

  private final PieceJointeService pieceJointeService;

  public PieceJointeClientController(PieceJointeService pieceJointeService) {
    this.pieceJointeService = pieceJointeService;
  }

  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public PieceJointeReponse ajouter(
      HttpServletRequest requete,
      @PathVariable Long demandeId,
      @RequestParam("fichier") MultipartFile fichier) {
    return PieceJointeReponse.depuis(
        pieceJointeService.ajouter(
            clientId(requete), demandeId, fichier.getOriginalFilename(), octets(fichier)));
  }

  @GetMapping
  public List<PieceJointeReponse> lister(HttpServletRequest requete, @PathVariable Long demandeId) {
    return pieceJointeService.lister(clientId(requete), demandeId).stream()
        .map(PieceJointeReponse::depuis)
        .toList();
  }

  @GetMapping("/{pieceId}/contenu")
  public ResponseEntity<InputStreamResource> telecharger(
      HttpServletRequest requete, @PathVariable Long demandeId, @PathVariable Long pieceId) {
    return ReponseFichier.depuis(
        pieceJointeService.telechargerPourClient(clientId(requete), demandeId, pieceId));
  }

  @DeleteMapping("/{pieceId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void supprimer(
      HttpServletRequest requete, @PathVariable Long demandeId, @PathVariable Long pieceId) {
    pieceJointeService.supprimer(clientId(requete), demandeId, pieceId);
  }

  private static byte[] octets(MultipartFile fichier) {
    try {
      return fichier.getBytes();
    } catch (IOException erreur) {
      throw new UncheckedIOException("Lecture du fichier envoye impossible", erreur);
    }
  }

  private Long clientId(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
