package fr.bahi27.application.user;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.user.JetonRepository;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.util.Optional;

/** Consultation et modification du profil de l'utilisateur connecte. */
public class ProfilService {

  private final UtilisateurRepository utilisateurRepository;
  private final JetonRepository jetonRepository;

  public ProfilService(
      UtilisateurRepository utilisateurRepository, JetonRepository jetonRepository) {
    this.utilisateurRepository = utilisateurRepository;
    this.jetonRepository = jetonRepository;
  }

  public Utilisateur consulter(Long utilisateurId) {
    return utilisateurRepository
        .trouverParId(utilisateurId)
        .orElseThrow(() -> new RessourceIntrouvableException("Utilisateur introuvable"));
  }

  /** Lu a chaque affichage : un changement de numero est vu tout de suite. */
  public ContactUtilisateur consulterContact(Long utilisateurId) {
    Utilisateur utilisateur = consulter(utilisateurId);
    return new ContactUtilisateur(utilisateur.getPrenom(), utilisateur.getTelephone());
  }

  public Utilisateur modifier(Long utilisateurId, ModificationProfilCommand commande) {
    Utilisateur utilisateur = consulter(utilisateurId);
    String emailNormalise = Utilisateur.normaliserEmail(commande.email());
    verifierEmailDisponible(utilisateur, emailNormalise);
    utilisateur.changerEmail(emailNormalise);
    utilisateur.modifierIdentite(commande.nom(), commande.prenom(), commande.telephone());
    return utilisateurRepository.sauvegarder(utilisateur);
  }

  /** Desactive le compte et revoque tous ses jetons : il ne peut plus se connecter. */
  public void desactiver(Long utilisateurId) {
    Utilisateur utilisateur = consulter(utilisateurId);
    utilisateur.desactiver();
    utilisateurRepository.sauvegarder(utilisateur);
    jetonRepository.supprimerTousPourUtilisateur(utilisateurId);
  }

  /** L'email normalise ne doit pas appartenir a un autre compte. */
  private void verifierEmailDisponible(Utilisateur utilisateur, String emailNormalise) {
    Optional<Utilisateur> titulaire = utilisateurRepository.trouverParEmail(emailNormalise);
    if (titulaire.isPresent() && !titulaire.get().getId().equals(utilisateur.getId())) {
      throw new RegleMetierException("Cet email est deja utilise");
    }
  }
}
