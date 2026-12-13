package fr.bahi27.domain.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class NomFichierTest {

  @Test
  void garde_un_nom_lisible_et_sans_chemin() {
    assertEquals("kbis 2026.pdf", NomFichier.nettoyer("C:\\dossier\\kbis 2026.pdf", "defaut"));
    assertEquals("passwd", NomFichier.nettoyer("../../etc/passwd", "defaut"));
    assertEquals("_script_.png", NomFichier.nettoyer("<script>.png", "defaut"));
    assertEquals("cache", NomFichier.nettoyer("...cache", "defaut"));
  }

  @Test
  void un_nom_absent_ou_vide_prend_la_valeur_par_defaut() {
    assertEquals("defaut", NomFichier.nettoyer(null, "defaut"));
    assertEquals("defaut", NomFichier.nettoyer("dossier/", "defaut"));
    assertEquals("defaut", NomFichier.nettoyer("...", "defaut"));
  }

  @Test
  void un_nom_trop_long_garde_sa_fin() {
    String nom = NomFichier.nettoyer("a".repeat(150) + ".pdf", "defaut");

    assertEquals(NomFichier.LONGUEUR_MAX, nom.length());
    assertEquals(true, nom.endsWith(".pdf"));
  }
}
