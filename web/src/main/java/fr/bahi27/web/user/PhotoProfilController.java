package fr.bahi27.web.user;

import fr.bahi27.application.user.PhotoProfilService;
import fr.bahi27.web.common.Telechargement;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.UncheckedIOException;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Photo de profil de l'utilisateur connecte : client ou artisan, la sienne seulement. */
@RestController
@RequestMapping("/api/utilisateurs/moi/photo")
public class PhotoProfilController {

  private final PhotoProfilService service;

  public PhotoProfilController(PhotoProfilService service) {
    this.service = service;
  }

  /** Remplace la photo precedente. */
  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public UtilisateurReponse enregistrer(
      HttpServletRequest requete, @RequestParam("fichier") MultipartFile fichier) {
    return UtilisateurReponse.depuis(service.enregistrer(titulaire(requete), octets(fichier)));
  }

  @GetMapping
  public ResponseEntity<InputStreamResource> lire(HttpServletRequest requete) {
    return Telechargement.prive(service.lire(titulaire(requete)));
  }

  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void supprimer(HttpServletRequest requete) {
    service.supprimer(titulaire(requete));
  }

  private static Long titulaire(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }

  private static byte[] octets(MultipartFile fichier) {
    try {
      return fichier.getBytes();
    } catch (IOException erreur) {
      throw new UncheckedIOException("Lecture de la photo envoyee impossible", erreur);
    }
  }
}
