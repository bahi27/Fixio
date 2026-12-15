package fr.bahi27.application.rgpd;

import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.mission.MissionRepository;
import fr.bahi27.domain.request.DemandeRepository;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.OffreRepository;
import fr.bahi27.domain.user.AdresseRepository;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.util.List;
import java.util.Optional;

/** Export RGPD : les donnees du compte connecte, lues dans une seule transaction. */
public class ExportDonneesService {

  private final UtilisateurRepository utilisateurRepository;
  private final AdresseRepository adresseRepository;
  private final ProfilArtisanRepository profilArtisanRepository;
  private final DemandeRepository demandeRepository;
  private final OffreRepository offreRepository;
  private final MissionRepository missionRepository;
  private final EchangesPersonnels echanges;
  private final Transaction transaction;

  public ExportDonneesService(
      UtilisateurRepository utilisateurRepository,
      AdresseRepository adresseRepository,
      ProfilArtisanRepository profilArtisanRepository,
      DemandeRepository demandeRepository,
      OffreRepository offreRepository,
      MissionRepository missionRepository,
      EchangesPersonnels echanges,
      Transaction transaction) {
    this.utilisateurRepository = utilisateurRepository;
    this.adresseRepository = adresseRepository;
    this.profilArtisanRepository = profilArtisanRepository;
    this.demandeRepository = demandeRepository;
    this.offreRepository = offreRepository;
    this.missionRepository = missionRepository;
    this.echanges = echanges;
    this.transaction = transaction;
  }

  public DonneesPersonnelles exporter(Long utilisateurId) {
    return transaction.executer(() -> lire(utilisateurId));
  }

  private DonneesPersonnelles lire(Long utilisateurId) {
    Utilisateur compte =
        utilisateurRepository
            .trouverParId(utilisateurId)
            .orElseThrow(() -> new RessourceIntrouvableException("Utilisateur introuvable"));
    Optional<ProfilArtisan> profil = profilArtisanRepository.trouverParUtilisateur(utilisateurId);
    return new DonneesPersonnelles(
        compte,
        adresseRepository.trouverParUtilisateur(utilisateurId),
        profil,
        Pages.toutes(page -> demandeRepository.trouverParClient(utilisateurId, page)),
        offres(profil),
        Pages.toutes(page -> missionRepository.trouverParUtilisateur(utilisateurId, null, page)),
        echanges.lire(utilisateurId, profil.map(ProfilArtisan::getId)));
  }

  private List<Offre> offres(Optional<ProfilArtisan> profil) {
    return profil
        .map(p -> Pages.toutes(page -> offreRepository.trouverParArtisan(p.getId(), page)))
        .orElse(List.of());
  }
}
