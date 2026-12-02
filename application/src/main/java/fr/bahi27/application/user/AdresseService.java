package fr.bahi27.application.user;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.user.Adresse;
import fr.bahi27.domain.user.AdresseRepository;
import java.time.Instant;
import java.util.List;

/** Gestion des adresses de l'utilisateur connecte ; une seule adresse par defaut. */
public class AdresseService {

  private final AdresseRepository adresseRepository;

  public AdresseService(AdresseRepository adresseRepository) {
    this.adresseRepository = adresseRepository;
  }

  public List<Adresse> lister(Long utilisateurId) {
    return adresseRepository.trouverParUtilisateur(utilisateurId);
  }

  public Adresse ajouter(Long utilisateurId, AdresseCommand commande) {
    List<Adresse> existantes = adresseRepository.trouverParUtilisateur(utilisateurId);
    boolean parDefaut = commande.parDefaut() || existantes.isEmpty();
    if (parDefaut) {
      retirerLeDefautDesAutres(existantes);
    }
    Adresse adresse =
        new Adresse(
            utilisateurId,
            commande.rue(),
            commande.codePostal(),
            commande.ville(),
            commande.pays(),
            parDefaut);
    return adresseRepository.sauvegarder(adresse);
  }

  public Adresse definirParDefaut(Long utilisateurId, Long adresseId) {
    List<Adresse> existantes = adresseRepository.trouverParUtilisateur(utilisateurId);
    Adresse cible = trouverAdresseDeLUtilisateur(existantes, adresseId);
    for (Adresse adresse : existantes) {
      if (adresse.getId().equals(cible.getId())) {
        adresse.marquerParDefaut();
      } else {
        adresse.retirerParDefaut();
      }
      adresseRepository.sauvegarder(adresse);
    }
    return cible;
  }

  public void supprimer(Long utilisateurId, Long adresseId) {
    List<Adresse> existantes = adresseRepository.trouverParUtilisateur(utilisateurId);
    Adresse cible = trouverAdresseDeLUtilisateur(existantes, adresseId);
    if (cible.estParDefaut() && existantes.size() > 1) {
      throw new RegleMetierException(
          "Choisissez d'abord une autre adresse par defaut avant de supprimer celle-ci");
    }
    cible.supprimer(Instant.now());
    adresseRepository.sauvegarder(cible);
  }

  /**
   * Ville et code postal d'une adresse du client. Adresse absente ou appartenant a un autre
   * utilisateur : meme reponse, pour ne pas reveler qu'elle existe.
   */
  public LieuIntervention trouverLieuIntervention(Long clientId, Long adresseId) {
    for (Adresse adresse : adresseRepository.trouverParUtilisateur(clientId)) {
      if (adresse.getId().equals(adresseId)) {
        return new LieuIntervention(adresse.getId(), adresse.getCodePostal(), adresse.getVille());
      }
    }
    throw new RessourceIntrouvableException("Adresse introuvable");
  }

  /**
   * Adresse entiere, meme supprimee depuis la publication : reservee a la creation d'une mission.
   * Absente ou d'un autre utilisateur : meme reponse.
   */
  public AdresseComplete trouverAdresseComplete(Long clientId, Long adresseId) {
    return adresseRepository
        .trouverParId(adresseId)
        .filter(adresse -> adresse.appartientA(clientId))
        .map(
            adresse ->
                new AdresseComplete(
                    adresse.getRue(),
                    adresse.getCodePostal(),
                    adresse.getVille(),
                    adresse.getPays()))
        .orElseThrow(() -> new RessourceIntrouvableException("Adresse introuvable"));
  }

  private void retirerLeDefautDesAutres(List<Adresse> adresses) {
    for (Adresse adresse : adresses) {
      if (adresse.estParDefaut()) {
        adresse.retirerParDefaut();
        adresseRepository.sauvegarder(adresse);
      }
    }
  }

  private Adresse trouverAdresseDeLUtilisateur(List<Adresse> adresses, Long adresseId) {
    return adresses.stream()
        .filter(adresse -> adresse.getId().equals(adresseId))
        .findFirst()
        .orElseThrow(() -> new RessourceIntrouvableException("Adresse introuvable"));
  }
}
