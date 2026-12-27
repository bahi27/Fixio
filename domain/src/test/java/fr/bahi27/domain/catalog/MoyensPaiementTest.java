package fr.bahi27.domain.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MoyensPaiementTest {

  private static ProfilArtisan profil() {
    return new ProfilArtisan(1L, "Plomberie Durand", "73282932000074", "Lyon", null);
  }

  @Test
  void l_artisan_choisit_les_moyens_de_paiement_qu_il_accepte() {
    ProfilArtisan profil = profil();

    profil.choisirMoyensPaiement(List.of(MoyenPaiement.VIREMENT, MoyenPaiement.CHEQUE));

    assertEquals(Set.of(MoyenPaiement.VIREMENT, MoyenPaiement.CHEQUE), profil.getMoyensPaiement());
  }
}
