package fr.bahi27.domain.user;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Utilisateur {

  /** Au-dela, le compte est verrouille quelques minutes : la force brute devient inutile. */
  public static final int MAX_ECHECS_CONNEXION = 5;

  public static final long DUREE_VERROUILLAGE_MINUTES = 15;

  private final Long id;
  private String email;
  private String motDePasseHash;
  private String nom;
  private String prenom;
  private String telephone;
  private final Role role;
  private StatutUtilisateur statut;
  private final Instant creeLe;
  private Instant modifieLe;
  private int nbEchecsConnexion;
  private Instant verrouilleJusqua;
  private Instant emailConfirmeLe;
  private final List<Adresse> adresses = new ArrayList<>();

  public Utilisateur(
      String email, String motDePasseHash, String nom, String prenom, String telephone, Role role) {
    this(
        null,
        email,
        motDePasseHash,
        nom,
        prenom,
        telephone,
        role,
        StatutUtilisateur.ACTIF,
        Instant.now(),
        Instant.now());
  }

  /** Reconstitue un utilisateur deja enregistre, identifiant, statut et dates compris. */
  public Utilisateur(
      Long id,
      String email,
      String motDePasseHash,
      String nom,
      String prenom,
      String telephone,
      Role role,
      StatutUtilisateur statut,
      Instant creeLe,
      Instant modifieLe) {
    this(
        id,
        email,
        motDePasseHash,
        nom,
        prenom,
        telephone,
        role,
        statut,
        creeLe,
        modifieLe,
        0,
        null);
  }

  /** Reconstitue un utilisateur avec son etat de verrouillage, adresse non confirmee. */
  public Utilisateur(
      Long id,
      String email,
      String motDePasseHash,
      String nom,
      String prenom,
      String telephone,
      Role role,
      StatutUtilisateur statut,
      Instant creeLe,
      Instant modifieLe,
      int nbEchecsConnexion,
      Instant verrouilleJusqua) {
    this(
        id,
        email,
        motDePasseHash,
        nom,
        prenom,
        telephone,
        role,
        statut,
        creeLe,
        modifieLe,
        nbEchecsConnexion,
        verrouilleJusqua,
        null);
  }

  /** Reconstitue un utilisateur complet, date de confirmation de l'adresse comprise. */
  public Utilisateur(
      Long id,
      String email,
      String motDePasseHash,
      String nom,
      String prenom,
      String telephone,
      Role role,
      StatutUtilisateur statut,
      Instant creeLe,
      Instant modifieLe,
      int nbEchecsConnexion,
      Instant verrouilleJusqua,
      Instant emailConfirmeLe) {
    this.id = id;
    this.email = normaliserEmail(email);
    this.motDePasseHash = motDePasseHash;
    this.nom = nom;
    this.prenom = prenom;
    this.telephone = telephone;
    this.role = role;
    this.statut = statut;
    this.creeLe = creeLe;
    this.modifieLe = modifieLe;
    this.nbEchecsConnexion = nbEchecsConnexion;
    this.verrouilleJusqua = verrouilleJusqua;
    this.emailConfirmeLe = emailConfirmeLe;
  }

  /** Une nouvelle adresse n'est pas encore confirmee. */
  public void changerEmail(String nouvelEmail) {
    String normalise = normaliserEmail(nouvelEmail);
    if (!normalise.equals(email)) {
      emailConfirmeLe = null;
    }
    this.email = normalise;
    this.modifieLe = Instant.now();
  }

  /** Le hachage est calcule en amont ; l'entite ne connait pas la politique de mot de passe. */
  public void changerMotDePasse(String nouveauMotDePasseHash) {
    if (nouveauMotDePasseHash == null || nouveauMotDePasseHash.isBlank()) {
      throw new RegleMetierException("Le mot de passe ne peut pas etre vide");
    }
    this.motDePasseHash = nouveauMotDePasseHash;
    this.modifieLe = Instant.now();
  }

  /** Met a jour l'identite ; les champs obligatoires ne peuvent pas devenir vides. */
  public void modifierIdentite(String nom, String prenom, String telephone) {
    if (nom == null || nom.isBlank() || prenom == null || prenom.isBlank()) {
      throw new RegleMetierException("Le nom et le prenom sont obligatoires");
    }
    this.nom = nom.trim();
    this.prenom = prenom.trim();
    this.telephone = telephone == null || telephone.isBlank() ? null : telephone.trim();
    this.modifieLe = Instant.now();
  }

  /** Une connexion n'est possible que sur un compte actif et non verrouille. */
  public void verifierPeutSeConnecter(Instant maintenant) {
    if (statut != StatutUtilisateur.ACTIF) {
      throw new RegleMetierException("Ce compte n'est pas actif");
    }
    if (estVerrouille(maintenant)) {
      throw new RegleMetierException("Ce compte est temporairement verrouille");
    }
  }

  public boolean estVerrouille(Instant maintenant) {
    return verrouilleJusqua != null && maintenant.isBefore(verrouilleJusqua);
  }

  /** Cinq echecs verrouillent le compte quinze minutes. */
  public void enregistrerEchecConnexion(Instant maintenant) {
    nbEchecsConnexion++;
    if (nbEchecsConnexion >= MAX_ECHECS_CONNEXION) {
      verrouilleJusqua = maintenant.plusSeconds(DUREE_VERROUILLAGE_MINUTES * 60);
      nbEchecsConnexion = 0;
    }
    modifieLe = maintenant;
  }

  public void reinitialiserEchecsConnexion() {
    nbEchecsConnexion = 0;
    verrouilleJusqua = null;
    modifieLe = Instant.now();
  }

  /**
   * Suspension par un administrateur : le compte ne peut plus se connecter. Un compte ADMIN n'est
   * jamais suspendu, sinon un administrateur pourrait en bloquer un autre, ou lui-meme.
   */
  public void suspendre(Instant maintenant) {
    if (role == Role.ADMIN) {
      throw new RegleMetierException("Un compte administrateur ne peut pas etre suspendu");
    }
    if (statut != StatutUtilisateur.ACTIF) {
      throw new RegleMetierException("Seul un compte actif peut etre suspendu");
    }
    statut = StatutUtilisateur.SUSPENDU;
    modifieLe = maintenant;
  }

  /** Seule une suspension se leve : un compte desactive par son titulaire le reste. */
  public void reactiver(Instant maintenant) {
    if (statut != StatutUtilisateur.SUSPENDU) {
      throw new RegleMetierException("Seul un compte suspendu peut etre reactive");
    }
    statut = StatutUtilisateur.ACTIF;
    modifieLe = maintenant;
  }

  public void confirmerEmail(Instant maintenant) {
    if (emailConfirmeLe == null) {
      emailConfirmeLe = maintenant;
      modifieLe = maintenant;
    }
  }

  public boolean estEmailConfirme() {
    return emailConfirmeLe != null;
  }

  public Instant getEmailConfirmeLe() {
    return emailConfirmeLe;
  }

  /**
   * Suppression du compte (RGPD) : plus rien ne designe la personne. Le compte reste, desactive,
   * pour que les missions passees gardent leurs deux parties.
   */
  public void anonymiser(String empreinteInutilisable, Instant maintenant) {
    email = "compte-supprime-" + id + "@supprime.invalid";
    motDePasseHash = empreinteInutilisable;
    nom = "Compte";
    prenom = "supprime";
    telephone = null;
    statut = StatutUtilisateur.DESACTIVE;
    emailConfirmeLe = null;
    adresses.clear();
    modifieLe = maintenant;
  }

  /** Email lisible par l'administrateur sans etre recopiable : premiere lettre et domaine. */
  public String emailMasque() {
    int arobase = email.indexOf('@');
    return email.charAt(0) + "***" + email.substring(arobase);
  }

  public void desactiver() {
    this.statut = StatutUtilisateur.DESACTIVE;
    this.modifieLe = Instant.now();
  }

  /** Ajoute une adresse ; si elle est par defaut, elle devient la seule. */
  public void ajouterAdresse(Adresse adresse) {
    if (adresse.estParDefaut()) {
      for (Adresse existante : adresses) {
        existante.retirerParDefaut();
      }
    }
    adresses.add(adresse);
  }

  /** Change l'adresse par defaut : les autres perdent le drapeau. */
  public void definirAdresseParDefaut(Adresse adresse) {
    if (!adresses.contains(adresse)) {
      throw new RegleMetierException("Cette adresse n'appartient pas a cet utilisateur");
    }
    for (Adresse existante : adresses) {
      existante.retirerParDefaut();
    }
    adresse.marquerParDefaut();
    modifieLe = Instant.now();
  }

  /** Normalise un email selon la regle metier : non vide, en minuscules, avec un arobase. */
  public static String normaliserEmail(String email) {
    if (email == null || email.isBlank()) {
      throw new RegleMetierException("L'email est obligatoire");
    }
    String emailNormalise = email.trim().toLowerCase(Locale.ROOT);
    if (!emailNormalise.contains("@")) {
      throw new RegleMetierException("L'email n'est pas valide");
    }
    return emailNormalise;
  }

  public Long getId() {
    return id;
  }

  public String getEmail() {
    return email;
  }

  public String getMotDePasseHash() {
    return motDePasseHash;
  }

  public String getNom() {
    return nom;
  }

  public String getPrenom() {
    return prenom;
  }

  public String getTelephone() {
    return telephone;
  }

  public Role getRole() {
    return role;
  }

  public StatutUtilisateur getStatut() {
    return statut;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getModifieLe() {
    return modifieLe;
  }

  public List<Adresse> getAdresses() {
    return List.copyOf(adresses);
  }

  public int getNbEchecsConnexion() {
    return nbEchecsConnexion;
  }

  public Instant getVerrouilleJusqua() {
    return verrouilleJusqua;
  }
}
