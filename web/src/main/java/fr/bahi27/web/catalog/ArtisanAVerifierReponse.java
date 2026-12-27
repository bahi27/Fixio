package fr.bahi27.web.catalog;

import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.StatutVerification;
import java.time.Instant;
import java.util.List;

/**
 * Ce dont l'ADMIN a besoin pour verifier une entreprise. L'email et le telephone sont sur la fiche
 * du compte ({@code utilisateurId}), dont chaque ouverture est journalisee.
 */
public record ArtisanAVerifierReponse(
    Long id,
    Long utilisateurId,
    String nomAffichage,
    String numeroSiret,
    String villeIntervention,
    String description,
    StatutVerification statutVerification,
    ResultatAnnuaire resultatAnnuaire,
    Instant creeLe,
    List<ProfilArtisanReponse.SpecialiteArtisanReponse> specialites) {

  public static ArtisanAVerifierReponse depuis(ProfilArtisan profil) {
    return new ArtisanAVerifierReponse(
        profil.getId(),
        profil.getUtilisateurId(),
        profil.getNomAffichage(),
        profil.getNumeroSiret(),
        profil.getVilleIntervention(),
        profil.getDescription(),
        profil.getStatutVerification(),
        profil.getSuivi().annuaire(),
        profil.getCreeLe(),
        profil.getSpecialites().stream()
            .map(ProfilArtisanReponse.SpecialiteArtisanReponse::depuis)
            .toList());
  }
}
