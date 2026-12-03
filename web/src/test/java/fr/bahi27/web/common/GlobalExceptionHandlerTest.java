package fr.bahi27.web.common;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.domain.common.AccesInterditException;
import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.common.QuotaAtteintException;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

class GlobalExceptionHandlerTest {

  private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
  private final MockHttpServletRequest requete = new MockHttpServletRequest("GET", "/test");

  @Test
  void regleMetierDonneUn400AvecLeMessageMetier() {
    ResponseEntity<ErrorResponse> reponse =
        handler.handleRegleMetier(new RegleMetierException("Regle violee"), requete);

    assertThat(reponse.getStatusCode().value()).isEqualTo(400);
    assertThat(reponse.getBody()).isNotNull();
    assertThat(reponse.getBody().message()).isEqualTo("Regle violee");
    assertThat(reponse.getBody().path()).isEqualTo("/test");
  }

  @Test
  void ressourceIntrouvableDonneUn404AvecLeMessage() {
    ResponseEntity<ErrorResponse> reponse =
        handler.handleRessourceIntrouvable(
            new RessourceIntrouvableException("Demande introuvable"), requete);

    assertThat(reponse.getStatusCode().value()).isEqualTo(404);
    assertThat(reponse.getBody().message()).isEqualTo("Demande introuvable");
    assertThat(reponse.getBody().path()).isEqualTo("/test");
  }

  @Test
  void accesInterditDonneUn403() {
    ResponseEntity<ErrorResponse> reponse =
        handler.handleAccesInterdit(new AccesInterditException("Profil non verifie"), requete);

    assertThat(reponse.getStatusCode().value()).isEqualTo(403);
    assertThat(reponse.getBody().message()).isEqualTo("Profil non verifie");
  }

  @Test
  void quotaAtteintDonneUn429AvecRetryAfter() {
    ResponseEntity<ErrorResponse> reponse =
        handler.handleQuotaAtteint(new QuotaAtteintException("Trop de demandes"), requete);

    assertThat(reponse.getStatusCode().value()).isEqualTo(429);
    assertThat(reponse.getHeaders().getFirst("Retry-After")).isEqualTo("3600");
    assertThat(reponse.getBody().message()).isEqualTo("Trop de demandes");
  }

  @Test
  void conflitDeConcurrenceDonneUn409() {
    ResponseEntity<ErrorResponse> reponse =
        handler.handleConflit(new ConflitDeConcurrenceException("Reessayez"), requete);

    assertThat(reponse.getStatusCode().value()).isEqualTo(409);
    assertThat(reponse.getBody().error()).isEqualTo("Conflict");
    assertThat(reponse.getBody().message()).isEqualTo("Reessayez");
  }

  @Test
  void fichierTropGrosDonneUn413() {
    ResponseEntity<ErrorResponse> reponse =
        handler.handleFichierTropGros(new MaxUploadSizeExceededException(5_242_880L), requete);

    assertThat(reponse.getStatusCode().value()).isEqualTo(413);
    assertThat(reponse.getBody().message()).isEqualTo("Le fichier ne peut pas depasser 5 Mo");
  }

  @Test
  void envoiSansLeChampFichierDonneUn400() {
    ResponseEntity<ErrorResponse> reponse =
        handler.handleEnvoiInvalide(new MissingServletRequestPartException("fichier"), requete);

    assertThat(reponse.getStatusCode().value()).isEqualTo(400);
  }

  @Test
  void typeDeContenuNonSupporteDonneUn415() {
    ResponseEntity<ErrorResponse> reponse =
        handler.handleTypeNonSupporte(
            new HttpMediaTypeNotSupportedException("application/json"), requete);

    assertThat(reponse.getStatusCode().value()).isEqualTo(415);
  }

  @Test
  void ressourceInconnueDonneUn404() {
    ResponseEntity<ErrorResponse> reponse =
        handler.handleNoResourceFound(
            new NoResourceFoundException(HttpMethod.GET, "/test", "introuvable"), requete);

    assertThat(reponse.getStatusCode().value()).isEqualTo(404);
    assertThat(reponse.getBody().message()).isEqualTo("Ressource non trouvee");
  }

  @Test
  void methodeNonSupporteDonneUn405() {
    ResponseEntity<ErrorResponse> reponse =
        handler.handleMethodNotSupported(
            new HttpRequestMethodNotSupportedException("POST"), requete);

    assertThat(reponse.getStatusCode().value()).isEqualTo(405);
    assertThat(reponse.getBody().message()).isEqualTo("Methode HTTP non supportee");
  }

  @Test
  void jsonIllisibleDonneUn400() {
    HttpMessageNotReadableException erreur =
        new HttpMessageNotReadableException("illisible", new MockHttpInputMessage(new byte[0]));

    ResponseEntity<ErrorResponse> reponse = handler.handleUnreadableBody(erreur, requete);

    assertThat(reponse.getStatusCode().value()).isEqualTo(400);
    assertThat(reponse.getBody().message()).isEqualTo("Requete JSON invalide");
  }

  @Test
  void validationListeLesChampsEnErreur() throws Exception {
    MethodArgumentNotValidException erreur = erreurDeValidation("nom", "Le nom est obligatoire");

    ResponseEntity<ErrorResponse> reponse = handler.handleValidation(erreur, requete);

    assertThat(reponse.getStatusCode().value()).isEqualTo(400);
    assertThat(reponse.getBody().validationErrors())
        .containsExactly(new ErrorResponse.ValidationError("nom", "Le nom est obligatoire"));
  }

  @Test
  void validationSansMessageUtiliseUnLibelleParDefaut() throws Exception {
    MethodArgumentNotValidException erreur = erreurDeValidation("nom", null);

    ResponseEntity<ErrorResponse> reponse = handler.handleValidation(erreur, requete);

    assertThat(reponse.getBody().validationErrors())
        .containsExactly(new ErrorResponse.ValidationError("nom", "Valeur invalide"));
  }

  @Test
  void erreurInattendueDonneUn500SansDetailTechnique() {
    ResponseEntity<ErrorResponse> reponse =
        handler.handleGeneralException(new IllegalStateException("secret interne"), requete);

    assertThat(reponse.getStatusCode().value()).isEqualTo(500);
    assertThat(reponse.getBody().message()).doesNotContain("secret interne");
  }

  private MethodArgumentNotValidException erreurDeValidation(String champ, String message)
      throws Exception {
    Method methode = Cible.class.getDeclaredMethod("valider", String.class);
    BeanPropertyBindingResult resultat = new BeanPropertyBindingResult(new Object(), "cible");
    resultat.addError(new FieldError("cible", champ, null, false, null, null, message));
    return new MethodArgumentNotValidException(new MethodParameter(methode, 0), resultat);
  }

  static class Cible {

    void valider(String valeur) {}
  }
}
