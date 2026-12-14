package fr.bahi27.web.common;

import fr.bahi27.domain.common.AccesInterditException;
import fr.bahi27.domain.common.AntivirusIndisponibleException;
import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.common.QuotaAtteintException;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.payment.PrestataireIndisponibleException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(RegleMetierException.class)
  public ResponseEntity<ErrorResponse> handleRegleMetier(
      RegleMetierException ex, HttpServletRequest request) {
    log.warn("Regle metier violee sur {}: {}", request.getRequestURI(), ex.getMessage());
    ErrorResponse error =
        ErrorResponse.of(
            HttpStatus.BAD_REQUEST.value(),
            HttpStatus.BAD_REQUEST.getReasonPhrase(),
            ex.getMessage(),
            request.getRequestURI());
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  /** Absente ou appartenant a autrui : la reponse est la meme, sans detail. */
  @ExceptionHandler(RessourceIntrouvableException.class)
  public ResponseEntity<ErrorResponse> handleRessourceIntrouvable(
      RessourceIntrouvableException ex, HttpServletRequest request) {
    log.warn("Ressource introuvable sur {}: {}", request.getRequestURI(), ex.getMessage());
    return reponse(HttpStatus.NOT_FOUND, ex.getMessage(), request);
  }

  @ExceptionHandler(AccesInterditException.class)
  public ResponseEntity<ErrorResponse> handleAccesInterdit(
      AccesInterditException ex, HttpServletRequest request) {
    log.warn("Acces interdit sur {}: {}", request.getRequestURI(), ex.getMessage());
    return reponse(HttpStatus.FORBIDDEN, ex.getMessage(), request);
  }

  /** Une autre requete a modifie la donnee entre-temps : l'utilisateur peut reessayer. */
  @ExceptionHandler(ConflitDeConcurrenceException.class)
  public ResponseEntity<ErrorResponse> handleConflit(
      ConflitDeConcurrenceException ex, HttpServletRequest request) {
    log.warn("Conflit de concurrence sur {}: {}", request.getRequestURI(), ex.getMessage());
    return reponse(HttpStatus.CONFLICT, ex.getMessage(), request);
  }

  /** Rien n'a change chez nous : le client peut reessayer plus tard. */
  @ExceptionHandler(PrestataireIndisponibleException.class)
  public ResponseEntity<ErrorResponse> handlePrestataireIndisponible(
      PrestataireIndisponibleException ex, HttpServletRequest request) {
    log.warn(
        "Prestataire de paiement indisponible sur {}: {}",
        request.getRequestURI(),
        ex.getMessage());
    return reponse(
        HttpStatus.SERVICE_UNAVAILABLE,
        "Le service de paiement ne répond pas : réessayez dans quelques minutes",
        request);
  }

  /** L'envoi est refuse sans rien stocker : le client peut le reprendre plus tard. */
  @ExceptionHandler(AntivirusIndisponibleException.class)
  public ResponseEntity<ErrorResponse> handleAntivirusIndisponible(
      AntivirusIndisponibleException ex, HttpServletRequest request) {
    log.warn("Analyse antivirus impossible sur {}: {}", request.getRequestURI(), ex.getMessage());
    return reponse(
        HttpStatus.SERVICE_UNAVAILABLE,
        "L'analyse antivirus ne répond pas : réessayez dans quelques minutes",
        request);
  }

  @ExceptionHandler(QuotaAtteintException.class)
  public ResponseEntity<ErrorResponse> handleQuotaAtteint(
      QuotaAtteintException ex, HttpServletRequest request) {
    log.warn("Quota atteint sur {}", request.getRequestURI());
    ResponseEntity<ErrorResponse> refus =
        reponse(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage(), request);
    return ResponseEntity.status(refus.getStatusCode())
        .header(
            HttpHeaders.RETRY_AFTER,
            String.valueOf(QuotaAtteintException.DELAI_AVANT_NOUVEL_ESSAI.toSeconds()))
        .body(refus.getBody());
  }

  /** Limite de multipart atteinte avant meme d'arriver au controle metier. */
  @ExceptionHandler(MaxUploadSizeExceededException.class)
  public ResponseEntity<ErrorResponse> handleFichierTropGros(
      MaxUploadSizeExceededException ex, HttpServletRequest request) {
    log.warn("Fichier trop volumineux sur {}", request.getRequestURI());
    return reponse(HttpStatus.CONTENT_TOO_LARGE, "Le fichier ne peut pas depasser 5 Mo", request);
  }

  @ExceptionHandler({MissingServletRequestPartException.class, MultipartException.class})
  public ResponseEntity<ErrorResponse> handleEnvoiInvalide(
      Exception ex, HttpServletRequest request) {
    log.warn("Envoi de fichier invalide sur {}", request.getRequestURI());
    return reponse(
        HttpStatus.BAD_REQUEST, "Le fichier doit etre envoye dans le champ 'fichier'", request);
  }

  /** Identifiant ou filtre illisible dans l'adresse, par exemple /demandes/abc. */
  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ErrorResponse> handleParametreInvalide(
      MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
    return reponse(HttpStatus.BAD_REQUEST, "Valeur invalide pour '" + ex.getName() + "'", request);
  }

  @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
  public ResponseEntity<ErrorResponse> handleTypeNonSupporte(
      HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
    return reponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Type de contenu non supporte", request);
  }

  @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
  public ResponseEntity<ErrorResponse> handleNoResourceFound(
      org.springframework.web.servlet.resource.NoResourceFoundException ex,
      HttpServletRequest request) {
    ErrorResponse error =
        ErrorResponse.of(
            HttpStatus.NOT_FOUND.value(),
            HttpStatus.NOT_FOUND.getReasonPhrase(),
            "Ressource non trouvee",
            request.getRequestURI());
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
  }

  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  public ResponseEntity<ErrorResponse> handleMethodNotSupported(
      HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
    ErrorResponse error =
        ErrorResponse.of(
            HttpStatus.METHOD_NOT_ALLOWED.value(),
            HttpStatus.METHOD_NOT_ALLOWED.getReasonPhrase(),
            "Methode HTTP non supportee",
            request.getRequestURI());
    return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(error);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ErrorResponse> handleUnreadableBody(
      HttpMessageNotReadableException ex, HttpServletRequest request) {
    ErrorResponse error =
        ErrorResponse.of(
            HttpStatus.BAD_REQUEST.value(),
            HttpStatus.BAD_REQUEST.getReasonPhrase(),
            "Requete JSON invalide",
            request.getRequestURI());
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleValidation(
      MethodArgumentNotValidException ex, HttpServletRequest request) {
    List<ErrorResponse.ValidationError> validationErrors =
        ex.getBindingResult().getFieldErrors().stream().map(this::toValidationError).toList();

    ErrorResponse error =
        ErrorResponse.ofValidation(
            HttpStatus.BAD_REQUEST.value(),
            HttpStatus.BAD_REQUEST.getReasonPhrase(),
            "Erreur de validation des donnees fournies",
            request.getRequestURI(),
            validationErrors);
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleGeneralException(
      Exception ex, HttpServletRequest request) {
    log.error("Erreur inattendue sur {}", request.getRequestURI(), ex);
    ErrorResponse error =
        ErrorResponse.of(
            HttpStatus.INTERNAL_SERVER_ERROR.value(),
            HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase(),
            "Une erreur interne est survenue. Veuillez reessayer plus tard.",
            request.getRequestURI());
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
  }

  private ErrorResponse.ValidationError toValidationError(FieldError fieldError) {
    String message =
        fieldError.getDefaultMessage() != null ? fieldError.getDefaultMessage() : "Valeur invalide";
    return new ErrorResponse.ValidationError(fieldError.getField(), message);
  }

  private static ResponseEntity<ErrorResponse> reponse(
      HttpStatus statut, String message, HttpServletRequest request) {
    ErrorResponse error =
        ErrorResponse.of(
            statut.value(), statut.getReasonPhrase(), message, request.getRequestURI());
    return ResponseEntity.status(statut).body(error);
  }
}
