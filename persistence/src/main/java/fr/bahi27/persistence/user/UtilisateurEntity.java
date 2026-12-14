package fr.bahi27.persistence.user;

import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "utilisateur")
public class UtilisateurEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true)
  private String email;

  @Column(name = "mot_de_passe_hash", nullable = false)
  private String motDePasseHash;

  @Column(nullable = false)
  private String nom;

  @Column(nullable = false)
  private String prenom;

  private String telephone;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Role role;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private StatutUtilisateur statut;

  @Column(name = "cree_le", nullable = false)
  private Instant creeLe;

  @Column(name = "modifie_le", nullable = false)
  private Instant modifieLe;

  @Column(name = "nb_echecs_connexion", nullable = false)
  private int nbEchecsConnexion;

  @Column(name = "verrouille_jusqua")
  private Instant verrouilleJusqua;

  @Column(name = "email_confirme_le")
  private Instant emailConfirmeLe;

  protected UtilisateurEntity() {
    // requis par JPA
  }

  public UtilisateurEntity(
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
    this.email = email;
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

  public int getNbEchecsConnexion() {
    return nbEchecsConnexion;
  }

  public Instant getVerrouilleJusqua() {
    return verrouilleJusqua;
  }

  public Instant getEmailConfirmeLe() {
    return emailConfirmeLe;
  }
}
