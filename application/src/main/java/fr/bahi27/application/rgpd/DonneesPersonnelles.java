package fr.bahi27.application.rgpd;

import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.user.Adresse;
import fr.bahi27.domain.user.Utilisateur;
import java.util.List;
import java.util.Optional;

/**
 * Tout ce que l'application garde sur un compte, pour l'export RGPD de son titulaire.
 *
 * @param photo photo de profil en adresse « data: », null s'il n'en a pas
 */
public record DonneesPersonnelles(
    Utilisateur compte,
    String photo,
    List<Adresse> adresses,
    Optional<ProfilArtisan> profilArtisan,
    List<Demande> demandes,
    List<Offre> offres,
    List<Mission> missions,
    EchangesPersonnels.Export echanges) {}
