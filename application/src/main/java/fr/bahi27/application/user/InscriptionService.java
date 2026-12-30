package fr.bahi27.application.user;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.RegleMotDePasse;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;

/** Cree un compte client ou artisan ; le role ADMIN n'est jamais accessible ici. */
public class InscriptionService {

  private final UtilisateurRepository utilisateurRepository;
  private final PasswordHasher passwordHasher;
  private final ConfirmationEmailService confirmationEmailService;

  public InscriptionService(
      UtilisateurRepository utilisateurRepository,
      PasswordHasher passwordHasher,
      ConfirmationEmailService confirmationEmailService) {
    this.utilisateurRepository = utilisateurRepository;
    this.passwordHasher = passwordHasher;
    this.confirmationEmailService = confirmationEmailService;
  }

  /** Le compte est cree puis le lien de confirmation part ; la connexion n'attend pas le clic. */
  public Utilisateur inscrire(InscriptionCommand commande) {
    Utilisateur cree = creer(commande);
    confirmationEmailService.envoyer(cree.getId());
    return cree;
  }

  /** Le compte seul, sans email : pour une transaction qui cree aussi le profil de l'artisan. */
  public Utilisateur creer(InscriptionCommand commande) {
    validerRoleEtTelephone(commande);
    RegleMotDePasse.valider(commande.motDePasse());
    Utilisateur utilisateur =
        new Utilisateur(
            commande.email(),
            passwordHasher.hacher(commande.motDePasse()),
            commande.nom(),
            commande.prenom(),
            commande.telephone(),
            commande.role());
    if (utilisateurRepository.trouverParEmail(utilisateur.getEmail()).isPresent()) {
      throw new RegleMetierException("Cet email est deja utilise");
    }
    return utilisateurRepository.sauvegarder(utilisateur);
  }

  /** Le client peut taire son numero ; l'artisan le donne, pour que son client puisse l'appeler. */
  private static void validerRoleEtTelephone(InscriptionCommand commande) {
    if (commande.role() != Role.CLIENT && commande.role() != Role.ARTISAN) {
      throw new RegleMetierException(
          "Seuls les roles CLIENT et ARTISAN sont accessibles a l'inscription");
    }
    boolean sansTelephone = commande.telephone() == null || commande.telephone().isBlank();
    if (commande.role() == Role.ARTISAN && sansTelephone) {
      throw new RegleMetierException("Le telephone est obligatoire pour un artisan");
    }
  }
}
