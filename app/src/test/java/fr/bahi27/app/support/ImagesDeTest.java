package fr.bahi27.app.support;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;

/** Vraies images pour les envois par HTTP. */
public final class ImagesDeTest {

  public static final String SECRET_GPS = "GPS 48.8584 2.2945";

  private ImagesDeTest() {}

  public static byte[] png() {
    return encoder("png");
  }

  /** Photo dont un bloc EXIF contient une position. */
  public static byte[] jpegAvecPosition() {
    byte[] exif = ("Exif\0\0" + SECRET_GPS).getBytes(StandardCharsets.US_ASCII);
    byte[] jpeg = encoder("jpg");
    ByteBuffer photo = ByteBuffer.allocate(jpeg.length + 4 + exif.length);
    photo.put(jpeg, 0, 2).putShort((short) 0xFFE1).putShort((short) (2 + exif.length)).put(exif);
    return photo.put(jpeg, 2, jpeg.length - 2).array();
  }

  private static byte[] encoder(String format) {
    try {
      ByteArrayOutputStream sortie = new ByteArrayOutputStream();
      ImageIO.write(new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB), format, sortie);
      return sortie.toByteArray();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
