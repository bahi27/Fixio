package fr.bahi27.domain.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class FormatImageTest {

  @Test
  void reconnaitUnJpeg() {
    byte[] debut = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0};

    assertEquals(FormatImage.JPEG, FormatImage.detecter(debut));
    assertEquals("image/jpeg", FormatImage.JPEG.getTypeMime());
  }

  @Test
  void reconnaitUnPng() {
    byte[] debut = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};

    assertEquals(FormatImage.PNG, FormatImage.detecter(debut));
    assertEquals("image/png", FormatImage.PNG.getTypeMime());
  }

  @Test
  void reconnaitUnWebp() {
    byte[] debut = "RIFF\0\0\0\0WEBP".getBytes(StandardCharsets.ISO_8859_1);

    assertEquals(FormatImage.WEBP, FormatImage.detecter(debut));
    assertEquals("image/webp", FormatImage.WEBP.getTypeMime());
  }

  @Test
  void refuseUnTexteMemeNommeCommeUneImage() {
    byte[] texte = "bonjour, je suis un texte".getBytes(StandardCharsets.UTF_8);

    assertThrows(RegleMetierException.class, () -> FormatImage.detecter(texte));
  }

  @Test
  void refuseUnRiffQuiNEstPasDuWebp() {
    byte[] wav = "RIFF\0\0\0\0WAVE".getBytes(StandardCharsets.ISO_8859_1);

    assertThrows(RegleMetierException.class, () -> FormatImage.detecter(wav));
  }

  @Test
  void refuseUnDebutTropCourtOuAbsent() {
    byte[] tropCourt = {(byte) 0x89, 'P', 'N'};

    assertThrows(RegleMetierException.class, () -> FormatImage.detecter(tropCourt));
    assertThrows(RegleMetierException.class, () -> FormatImage.detecter(new byte[0]));
    assertThrows(RegleMetierException.class, () -> FormatImage.detecter(null));
  }

  @Test
  void refuseUnGif() {
    byte[] gif = "GIF89a\0\0\0\0\0\0".getBytes(StandardCharsets.ISO_8859_1);

    assertThrows(RegleMetierException.class, () -> FormatImage.detecter(gif));
  }
}
