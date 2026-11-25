package fr.bahi27.application.user;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.user.Adresse;
import fr.bahi27.domain.user.AdresseRepository;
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
    adresseRepository.supprimer(cible.getId());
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
        .orElseThrow(() -> new RegleMetierException("Adresse introuvable"));
  }
}
