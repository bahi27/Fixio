package fr.bahi27.web.common;

import fr.bahi27.application.request.FichierTelecharge;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/**
 * Reponse de telechargement : toujours en piece jointe, avec le type verifie a l'envoi et nosniff,
 * pour que le navigateur n'interprete jamais le contenu.
 */
public final class Telechargement {

  private Telechargement() {}

  public static ResponseEntity<InputStreamResource> enPieceJointe(
      String nomFichier, String typeMime, long tailleOctets, InputStream contenu) {
    return entetes(nomFichier, typeMime, tailleOctets).body(new InputStreamResource(contenu));
  }

  /** Document prive : en plus, aucun cache ne doit en garder de copie. */
  public static ResponseEntity<InputStreamResource> prive(
      String nomFichier, String typeMime, long tailleOctets, InputStream contenu) {
    return entetes(nomFichier, typeMime, tailleOctets)
        .cacheControl(CacheControl.noStore())
        .body(new InputStreamResource(contenu));
  }

  public static ResponseEntity<InputStreamResource> prive(FichierTelecharge fichier) {
    return prive(
        fichier.nomFichier(), fichier.typeMime(), fichier.tailleOctets(), fichier.contenu());
  }

  private static ResponseEntity.BodyBuilder entetes(
      String nomFichier, String typeMime, long tailleOctets) {
    ContentDisposition disposition =
        ContentDisposition.attachment().filename(nomFichier, StandardCharsets.UTF_8).build();
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(typeMime))
        .contentLength(tailleOctets)
        .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
        .header("X-Content-Type-Options", "nosniff");
  }
}
