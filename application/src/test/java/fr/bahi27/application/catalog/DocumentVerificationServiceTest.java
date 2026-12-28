package fr.bahi27.application.catalog;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.audit.FakeAudit;
import fr.bahi27.application.request.FakeAntivirus;
import fr.bahi27.application.request.FakeFileStorage;
import fr.bahi27.application.request.TransactionDirecte;
import fr.bahi27.domain.catalog.DocumentVerification;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DocumentVerificationServiceTest {

  private static final Long ARTISAN = 10L;
  private static final Acteur ACTEUR = new Acteur(ARTISAN, "203.0.113.4");
  private static final Acteur ADMIN = new Acteur(99L, "198.51.100.1");
  private static final byte[] PDF = "%PDF-1.7\n1 0 obj\n".getBytes(StandardCharsets.US_ASCII);

  private FakeProfilArtisanRepository profils;
  private FakeDocumentVerificationRepository documents;
  private FakeFileStorage stockage;
  private final FakeAntivirus antivirus = new FakeAntivirus();
  private FakeAudit audit;
  private DocumentVerificationService service;
  private Long profilId;

  @BeforeEach
  void preparer() {
    profils = new FakeProfilArtisanRepository();
    documents = new FakeDocumentVerificationRepository();
    stockage = new FakeFileStorage();
    audit = new FakeAudit();
    service =
        new DocumentVerificationService(
            profils, documents, stockage, audit, new TransactionDirecte(), antivirus);
    profilId =
        new ProfilArtisanService(
                profils, new FakeSpecialiteRepository(), s -> ResultatAnnuaire.ACTIF)
            .creer(
                ARTISAN,
                new CreationProfilCommand("Plomberie Durand", "10000000000008", "Lyon", null))
            .getId();
  }

  @Test
  void l_artisan_envoie_un_pdf_garde_tel_quel_et_journalise() {
    DocumentVerification document = service.envoyer(ACTEUR, "C:\\docs\\kbis.pdf", PDF);

    assertEquals("kbis.pdf", document.getNomFichier());
    assertEquals("application/pdf", document.getTypeMime());
    assertEquals(1, stockage.nombreFichiers());
    assertArrayEquals(PDF, lire(service.telecharger(ADMIN, profilId, document.getId())));
    assertEquals(
        java.util.List.of(ActionAudit.DOCUMENT_ENVOYE, ActionAudit.DOCUMENT_CONSULTE),
        audit.evenements().stream().map(EvenementAudit::action).toList());
    assertEquals("203.0.113.4", audit.evenements().getFirst().adresseIp());
  }

  @Test
  void un_document_infecte_est_refuse_sans_rien_stocker_ni_journaliser() {
    antivirus.infecter();

    assertThrows(RegleMetierException.class, () -> service.envoyer(ACTEUR, "kbis.pdf", PDF));

    assertEquals(0, stockage.nombreFichiers());
    assertTrue(audit.evenements().isEmpty());
  }

  @Test
  void une_image_est_reconstruite_sans_ses_metadonnees() {
    DocumentVerification document = service.envoyer(ACTEUR, "identite.png", png());

    assertEquals("image/png", document.getTypeMime());
    assertEquals(document.getTailleOctets(), lire(service.telecharger(ADMIN, profilId, 1L)).length);
  }

  @Test
  void un_contenu_inconnu_ou_vide_est_refuse_quel_que_soit_son_nom() {
    assertThrows(
        RegleMetierException.class,
        () -> service.envoyer(ACTEUR, "kbis.pdf", "<html>".getBytes(StandardCharsets.UTF_8)));
    assertThrows(RegleMetierException.class, () -> service.envoyer(ACTEUR, "vide.pdf", null));
    assertThrows(
        RegleMetierException.class,
        () ->
            service.envoyer(
                ACTEUR, "gros.pdf", new byte[(int) DocumentVerification.TAILLE_MAX_OCTETS + 1]));
    assertEquals(0, stockage.nombreFichiers());
  }

  @Test
  void trois_documents_au_plus() {
    for (int i = 0; i < DocumentVerification.NOMBRE_MAX; i++) {
      service.envoyer(ACTEUR, "doc" + i + ".pdf", PDF);
    }

    assertThrows(RegleMetierException.class, () -> service.envoyer(ACTEUR, "quatre.pdf", PDF));
    assertEquals(3, service.lister(ARTISAN).size());
  }

  @Test
  void un_profil_deja_decide_ne_recoit_plus_de_document() {
    profils.marquerVerifie(profilId);

    assertThrows(RegleMetierException.class, () -> service.envoyer(ACTEUR, "kbis.pdf", PDF));
  }

  @Test
  void l_attestation_d_assurance_s_envoie_apres_la_decision_et_remplace_l_ancienne() {
    profils.marquerVerifie(profilId);
    service.envoyerAssurance(ACTEUR, "2026.pdf", PDF);

    DocumentVerification nouvelle = service.envoyerAssurance(ACTEUR, "2027.pdf", PDF);

    assertEquals(
        java.util.List.of(nouvelle.getId()),
        service.lister(ARTISAN).stream().map(DocumentVerification::getId).toList());
    assertTrue(nouvelle.estAssurance());
    assertEquals(1, stockage.nombreFichiers());
  }

  @Test
  void une_attestation_refusee_laisse_l_ancienne_en_place() {
    service.envoyerAssurance(ACTEUR, "2026.pdf", PDF);
    antivirus.infecter();

    assertThrows(
        RegleMetierException.class, () -> service.envoyerAssurance(ACTEUR, "2027.pdf", PDF));

    assertEquals("2026.pdf", service.lister(ARTISAN).getFirst().getNomFichier());
  }

  @Test
  void sans_profil_aucun_document() {
    Acteur inconnu = new Acteur(404L, null);

    assertThrows(RessourceIntrouvableException.class, () -> service.envoyer(inconnu, "a.pdf", PDF));
    assertThrows(RessourceIntrouvableException.class, () -> service.lister(404L));
  }

  @Test
  void un_echec_d_ecriture_n_enregistre_rien_de_visible() {
    stockage.mettreEnPanne();

    assertThrows(UncheckedIOException.class, () -> service.envoyer(ACTEUR, "kbis.pdf", PDF));
  }

  @Test
  void l_artisan_retire_son_document_ligne_et_fichier() {
    DocumentVerification document = service.envoyer(ACTEUR, "kbis.pdf", PDF);

    service.supprimer(ACTEUR, document.getId());

    assertEquals(0, documents.nombre());
    assertEquals(0, stockage.nombreFichiers());
    assertEquals(ActionAudit.DOCUMENT_SUPPRIME, audit.evenements().getLast().action());
  }

  @Test
  void le_document_d_un_autre_profil_est_introuvable() {
    DocumentVerification document = service.envoyer(ACTEUR, "kbis.pdf", PDF);
    Long autreProfil =
        new ProfilArtisanService(
                profils, new FakeSpecialiteRepository(), s -> ResultatAnnuaire.ACTIF)
            .creer(20L, new CreationProfilCommand("Autre", "10000000000016", "Lyon", null))
            .getId();

    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.supprimer(new Acteur(20L, null), document.getId()));
    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.telecharger(ADMIN, autreProfil, document.getId()));
    assertThrows(RessourceIntrouvableException.class, () -> service.listerPourAdministrateur(999L));
    assertEquals(1, service.listerPourAdministrateur(profilId).size());
  }

  @Test
  void la_purge_supprime_seulement_les_documents_echus() {
    DocumentVerification echu = service.envoyer(ACTEUR, "echu.pdf", PDF);
    DocumentVerification futur = service.envoyer(ACTEUR, "futur.pdf", PDF);
    service.envoyer(ACTEUR, "en-cours.pdf", PDF);
    planifier(echu, Instant.now().minusSeconds(1));
    planifier(futur, Instant.now().plusSeconds(3600));

    assertEquals(1, service.purgerLesDocumentsEchus());

    assertEquals(2, documents.nombre());
    assertEquals(2, stockage.nombreFichiers());
    EvenementAudit purge = audit.evenements().getLast();
    assertEquals(ActionAudit.DOCUMENT_PURGE, purge.action());
    assertEquals(null, purge.acteurId());
    assertEquals(0, service.purgerLesDocumentsEchus());
  }

  @Test
  void un_document_planifie_ne_compte_plus_dans_la_limite() {
    DocumentVerification ancien = service.envoyer(ACTEUR, "ancien.pdf", PDF);
    service.envoyer(ACTEUR, "b.pdf", PDF);
    service.envoyer(ACTEUR, "c.pdf", PDF);
    planifier(ancien, Instant.now().plusSeconds(3600));

    assertFalse(service.envoyer(ACTEUR, "d.pdf", PDF).getNomFichier().isEmpty());
    assertTrue(documents.trouverParId(ancien.getId()).isPresent());
  }

  private void planifier(DocumentVerification document, Instant date) {
    DocumentVerification enBase = documents.trouverParId(document.getId()).orElseThrow();
    enBase.planifierSuppression(date);
    documents.sauvegarder(enBase);
  }

  private static byte[] lire(DocumentTelecharge telecharge) {
    try {
      return telecharge.contenu().readAllBytes();
    } catch (IOException erreur) {
      throw new UncheckedIOException(erreur);
    }
  }

  private static byte[] png() {
    try {
      ByteArrayOutputStream sortie = new ByteArrayOutputStream();
      ImageIO.write(new BufferedImage(4, 3, BufferedImage.TYPE_INT_RGB), "png", sortie);
      return sortie.toByteArray();
    } catch (IOException erreur) {
      throw new UncheckedIOException(erreur);
    }
  }
}
