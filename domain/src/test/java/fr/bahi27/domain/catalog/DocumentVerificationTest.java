package fr.bahi27.domain.catalog;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DocumentVerificationTest {

  private static final Instant MAINTENANT = Instant.parse("2026-12-13T10:00:00Z");

  @Test
  void le_format_vient_du_contenu() {
    assertEquals(FormatDocument.PDF, FormatDocument.detecter(octets("%PDF-1.7\n")));
    assertEquals(
        FormatDocument.JPEG,
        FormatDocument.detecter(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0}));
    assertEquals(
        FormatDocument.PNG,
        FormatDocument.detecter(new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A}));
    assertTrue(FormatDocument.PNG.estUneImage());
    assertFalse(FormatDocument.PDF.estUneImage());
  }

  @Test
  void un_autre_contenu_est_refuse_quel_que_soit_son_nom() {
    assertThrows(RegleMetierException.class, () -> FormatDocument.detecter(octets("<html>")));
    assertThrows(RegleMetierException.class, () -> FormatDocument.detecter(octets("%PD")));
    assertThrows(RegleMetierException.class, () -> FormatDocument.detecter(null));
  }

  @Test
  void un_nouveau_document_a_une_cle_aleatoire_et_un_nom_nettoye() {
    DocumentVerification document =
        new DocumentVerification(4L, "../../etc/<kbis>.pdf", FormatDocument.PDF, 1200, MAINTENANT);

    assertEquals("_kbis_.pdf", document.getNomFichier());
    assertEquals("application/pdf", document.getTypeMime());
    assertEquals(document.getCleStockage(), UUID.fromString(document.getCleStockage()).toString());
    assertNotEquals(
        document.getCleStockage(),
        new DocumentVerification(4L, "a.pdf", FormatDocument.PDF, 1, MAINTENANT).getCleStockage());
    assertTrue(document.estEnCours());
    assertNull(document.getSupprimerApres());
    assertEquals(
        "document",
        new DocumentVerification(4L, null, FormatDocument.PDF, 1, MAINTENANT).getNomFichier());
  }

  @Test
  void la_taille_est_bornee_a_5_mo() {
    assertThrows(RegleMetierException.class, () -> DocumentVerification.verifierTaille(0));
    assertThrows(
        RegleMetierException.class,
        () -> DocumentVerification.verifierTaille(DocumentVerification.TAILLE_MAX_OCTETS + 1));
    assertDoesNotThrow(
        () -> DocumentVerification.verifierTaille(DocumentVerification.TAILLE_MAX_OCTETS));
    assertThrows(
        RegleMetierException.class,
        () -> new DocumentVerification(null, "a.pdf", FormatDocument.PDF, 10, MAINTENANT));
  }

  @Test
  void trois_documents_au_plus_et_seulement_en_attente() {
    assertDoesNotThrow(() -> DocumentVerification.verifierEnvoi(StatutVerification.EN_ATTENTE, 2));
    assertThrows(
        RegleMetierException.class,
        () -> DocumentVerification.verifierEnvoi(StatutVerification.EN_ATTENTE, 3));
    assertThrows(
        RegleMetierException.class,
        () -> DocumentVerification.verifierEnvoi(StatutVerification.VERIFIE, 0));
    assertThrows(
        RegleMetierException.class,
        () -> DocumentVerification.verifierEnvoi(StatutVerification.REFUSE, 0));
  }

  @Test
  void la_suppression_planifiee_garde_la_date_la_plus_proche() {
    DocumentVerification document =
        new DocumentVerification(4L, "a.pdf", FormatDocument.PDF, 10, MAINTENANT);

    document.planifierSuppression(MAINTENANT.plusSeconds(600));
    document.planifierSuppression(MAINTENANT.plusSeconds(900));
    assertEquals(MAINTENANT.plusSeconds(600), document.getSupprimerApres());
    document.planifierSuppression(MAINTENANT);
    assertEquals(MAINTENANT, document.getSupprimerApres());
    assertFalse(document.estEnCours());
  }

  private static byte[] octets(String texte) {
    return texte.getBytes(StandardCharsets.US_ASCII);
  }
}
