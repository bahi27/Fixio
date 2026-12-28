package fr.bahi27.application.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.request.FakeFileStorage;
import fr.bahi27.application.request.ImagesDeTest;
import fr.bahi27.application.request.TransactionDirecte;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import java.io.IOException;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PhotoProfilServiceTest {

  private final FakeUtilisateurRepository utilisateurs = new FakeUtilisateurRepository();
  private final FakeFileStorage stockage = new FakeFileStorage();
  private final TransactionDirecte transaction = new TransactionDirecte();
  private final PhotoProfilService service =
      new PhotoProfilService(utilisateurs, stockage, contenu -> {}, transaction);
  private Long id;

  @BeforeEach
  void preparer() {
    id =
        utilisateurs
            .sauvegarder(new Utilisateur("lea@exemple.fr", "h", "Moreau", "Lea", null, Role.CLIENT))
            .getId();
  }

  @Test
  void la_photo_enregistree_est_reduite_et_ne_dit_plus_ou_elle_a_ete_prise() throws IOException {
    byte[] photo =
        ImagesDeTest.jpegAvecExif(ImagesDeTest.rougeEtBleu(1200, 800), 1, ByteOrder.BIG_ENDIAN);

    service.enregistrer(id, photo);

    byte[] lue = service.lire(id).contenu().readAllBytes();
    assertEquals(PhotoProfilService.COTE_MAX, ImagesDeTest.decoder(lue).getWidth());
    assertFalse(new String(lue, StandardCharsets.ISO_8859_1).contains(ImagesDeTest.SECRET_GPS));
  }

  @Test
  void une_nouvelle_photo_remplace_l_ancienne_et_efface_son_fichier() {
    String premiere = version(service.enregistrer(id, ImagesDeTest.png()));
    String seconde = version(service.enregistrer(id, ImagesDeTest.png()));

    assertNotEquals(premiere, seconde);
    assertEquals(1, stockage.nombreFichiers());
  }

  @Test
  void retirer_la_photo_efface_le_fichier_et_la_rend_introuvable() {
    service.enregistrer(id, ImagesDeTest.png());

    service.supprimer(id);

    assertEquals(0, stockage.nombreFichiers());
    assertThrows(RessourceIntrouvableException.class, () -> service.lire(id));
  }

  @Test
  void un_fichier_vide_trop_lourd_ou_d_un_autre_format_est_refuse() {
    byte[] pdf = "%PDF-1.7 pas une image".getBytes(StandardCharsets.US_ASCII);

    assertThrows(RegleMetierException.class, () -> service.enregistrer(id, null));
    assertThrows(RegleMetierException.class, () -> service.enregistrer(id, pdf));
    assertThrows(
        RegleMetierException.class, () -> service.enregistrer(id, new byte[5 * 1024 * 1024 + 1]));
    assertEquals(0, stockage.nombreFichiers());
  }

  @Test
  void une_photo_refusee_par_l_antivirus_laisse_l_ancienne_en_place() {
    String avant = version(service.enregistrer(id, ImagesDeTest.png()));
    PhotoProfilService infectee =
        new PhotoProfilService(
            utilisateurs,
            stockage,
            contenu -> {
              throw new RegleMetierException("Fichier refuse");
            },
            transaction);

    assertThrows(RegleMetierException.class, () -> infectee.enregistrer(id, ImagesDeTest.png()));

    assertEquals(avant, version(utilisateurs.retrouver(id)));
    assertTrue(stockage.nombreFichiers() == 1);
  }

  private static String version(Utilisateur utilisateur) {
    return utilisateur.getPhoto().orElseThrow().version();
  }
}
