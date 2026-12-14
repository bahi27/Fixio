package fr.bahi27.application.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.common.RegleMetierException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Le SIRET saisi est controle dans l'annuaire, par un faux annuaire : aucun appel reseau. */
class ControleAnnuaireServiceTest {

  private static final String SIRET = "10000000000008";
  private static final String AUTRE_SIRET = "10000000000016";

  private final Map<String, ResultatAnnuaire> annuaire = new HashMap<>();
  private final List<String> consultes = new ArrayList<>();
  private FakeProfilArtisanRepository profils;
  private ProfilArtisanService service;

  @BeforeEach
  void preparer() {
    profils = new FakeProfilArtisanRepository();
    service =
        new ProfilArtisanService(
            profils,
            new FakeSpecialiteRepository(),
            siret -> {
              consultes.add(siret);
              return annuaire.getOrDefault(siret, ResultatAnnuaire.NON_CONTROLE);
            });
  }

  @Test
  void la_creation_garde_le_resultat_de_l_annuaire() {
    annuaire.put(SIRET, ResultatAnnuaire.INTROUVABLE);

    var profil = service.creer(1L, commande(" " + SIRET + " "));

    assertEquals(List.of(SIRET), consultes);
    assertEquals(ResultatAnnuaire.INTROUVABLE, profil.getSuivi().annuaire());
  }

  @Test
  void un_annuaire_injoignable_ne_bloque_pas_l_artisan() {
    assertEquals(
        ResultatAnnuaire.NON_CONTROLE, service.creer(1L, commande(SIRET)).getSuivi().annuaire());
  }

  @Test
  void un_etablissement_ferme_n_est_pas_enregistre() {
    annuaire.put(SIRET, ResultatAnnuaire.FERME);

    assertThrows(RegleMetierException.class, () -> service.creer(1L, commande(SIRET)));
    assertTrue(profils.tous().isEmpty());
  }

  @Test
  void un_siret_invalide_n_est_jamais_envoye_a_l_annuaire() {
    assertThrows(RegleMetierException.class, () -> service.creer(1L, commande("12345678901234")));
    assertTrue(consultes.isEmpty());
  }

  @Test
  void le_changement_de_siret_est_controle_a_son_tour() {
    annuaire.put(SIRET, ResultatAnnuaire.ACTIF);
    annuaire.put(AUTRE_SIRET, ResultatAnnuaire.FERME);
    service.creer(1L, commande(SIRET));

    assertThrows(RegleMetierException.class, () -> service.changerSiret(1L, AUTRE_SIRET));
    assertEquals(SIRET, service.consulter(1L).getNumeroSiret());
    annuaire.put(AUTRE_SIRET, ResultatAnnuaire.ACTIF);
    assertEquals(
        ResultatAnnuaire.ACTIF, service.changerSiret(1L, AUTRE_SIRET).getSuivi().annuaire());
  }

  private static CreationProfilCommand commande(String siret) {
    return new CreationProfilCommand("Plomberie Durand", siret, "Lyon", null);
  }
}
