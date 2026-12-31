package fr.bahi27.domain.request;

import java.util.List;
import java.util.Set;

/**
 * Ce qu'un artisan peut voir d'une demande et de ses pieces jointes : une demande publiee de sa
 * specialite, non masquee, s'il est verifie, puis, une fois la demande attribuee, seulement s'il a
 * ete retenu.
 *
 * @param verifie profil artisan au statut VERIFIE
 * @param specialiteIds specialites declarees dans son profil
 * @param codesPostauxTropLoin trop loin de sa ville pour qu'il en voie les demandes
 * @param retenu son offre sur cette demande a ete acceptee
 */
public record AccesArtisan(
    boolean verifie, List<Long> specialiteIds, Set<String> codesPostauxTropLoin, boolean retenu) {

  public AccesArtisan {
    specialiteIds = List.copyOf(specialiteIds);
    codesPostauxTropLoin = Set.copyOf(codesPostauxTropLoin);
  }

  public boolean peutConsulter(Demande demande) {
    if (demande.getStatut() == StatutDemande.PUBLIEE) {
      return verifie
          && !demande.estMasquee()
          && specialiteIds.contains(demande.getSpecialiteId())
          && !codesPostauxTropLoin.contains(demande.getCodePostal());
    }
    if (demande.getStatut() == StatutDemande.ATTRIBUEE) {
      return retenu;
    }
    return false;
  }
}
