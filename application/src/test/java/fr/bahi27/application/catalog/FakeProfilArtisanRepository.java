package fr.bahi27.application.catalog;

import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Repository en memoire : les tests de service n'ont pas besoin de base. */
public class FakeProfilArtisanRepository implements ProfilArtisanRepository {

  private final Map<Long, ProfilArtisan> profils = new LinkedHashMap<>();
  private long prochainId = 1;

  @Override
  public Optional<ProfilArtisan> trouverParId(Long id) {
    return Optional.ofNullable(profils.get(id));
  }

  @Override
  public Optional<ProfilArtisan> trouverParUtilisateur(Long utilisateurId) {
    return profils.values().stream()
        .filter(profil -> profil.getUtilisateurId().equals(utilisateurId))
        .findFirst();
  }

  @Override
  public Optional<ProfilArtisan> trouverParSiret(String numeroSiret) {
    return profils.values().stream()
        .filter(profil -> profil.getNumeroSiret().equals(numeroSiret))
        .findFirst();
  }

  @Override
  public PageResultat<ProfilArtisan> rechercher(Long specialiteId, String ville, PageRequete page) {
    List<ProfilArtisan> trouves =
        profils.values().stream()
            .filter(ProfilArtisan::estVerifie)
            .filter(profil -> profil.getVilleNormalisee().equals(ville))
            .filter(
                profil ->
                    profil.getSpecialites().stream()
                        .anyMatch(specialite -> specialite.getSpecialiteId().equals(specialiteId)))
            .toList();
    return PaginationEnMemoire.extraire(new ArrayList<>(trouves), page);
  }

  @Override
  public PageResultat<ProfilArtisan> trouverParStatut(StatutVerification statut, PageRequete page) {
    List<ProfilArtisan> trouves =
        profils.values().stream()
            .filter(profil -> profil.getStatutVerification() == statut)
            .toList();
    return PaginationEnMemoire.extraire(new ArrayList<>(trouves), page);
  }

  @Override
  public List<ProfilArtisan> trouverDisponibles(String villeNormalisee) {
    return profils.values().stream()
        .filter(profil -> profil.estVerifie() && profil.estDisponible())
        .filter(profil -> profil.getVilleNormalisee().equals(villeNormalisee))
        .toList();
  }

  @Override
  public List<ProfilArtisan> trouverParIds(List<Long> ids) {
    List<ProfilArtisan> trouves = new ArrayList<>();
    for (Long id : ids) {
      if (profils.containsKey(id)) {
        trouves.add(profils.get(id));
      }
    }
    return trouves;
  }

  @Override
  public ProfilArtisan sauvegarder(ProfilArtisan profil) {
    Long id = profil.getId() == null ? prochainId++ : profil.getId();
    ProfilArtisan enregistre = copierAvecId(profil, id);
    profils.put(id, enregistre);
    return enregistre;
  }

  /** Preparation des tests : le profil passe VERIFIE comme apres la decision d'un ADMIN. */
  public void marquerVerifie(Long profilId) {
    ProfilArtisan profil = trouverParId(profilId).orElseThrow();
    profil.verifier();
    sauvegarder(profil);
  }

  public List<ProfilArtisan> tous() {
    return List.copyOf(profils.values());
  }

  private static ProfilArtisan copierAvecId(ProfilArtisan profil, Long id) {
    ProfilArtisan copie =
        new ProfilArtisan(
            id,
            profil.getUtilisateurId(),
            profil.getNomAffichage(),
            profil.getNumeroSiret(),
            profil.getVilleIntervention(),
            profil.getDescription(),
            profil.estDisponible(),
            profil.getStatutVerification(),
            profil.getNoteMoyenne(),
            profil.getNombreAvis(),
            profil.getCreeLe(),
            profil.getModifieLe(),
            profil.getSpecialites(),
            profil.getSuivi());
    copie.choisirMoyensPaiement(profil.getMoyensPaiement());
    return copie;
  }
}
