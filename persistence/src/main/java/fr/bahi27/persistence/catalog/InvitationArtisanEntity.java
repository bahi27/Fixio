package fr.bahi27.persistence.catalog;

import fr.bahi27.domain.catalog.InvitationArtisan;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "invitation_artisan")
public class InvitationArtisanEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true)
  private String empreinte;

  @Column(name = "numero_siret", nullable = false, unique = true)
  private String numeroSiret;

  @Column(nullable = false)
  private String telephone;

  @Column(name = "nom_affichage", nullable = false)
  private String nomAffichage;

  @Column(name = "ville_intervention", nullable = false)
  private String villeIntervention;

  @Column(name = "specialite_id", nullable = false)
  private Long specialiteId;

  @Column(name = "expire_le", nullable = false)
  private Instant expireLe;

  protected InvitationArtisanEntity() {
    // requis par JPA
  }

  InvitationArtisanEntity(InvitationArtisan invitation) {
    this.id = invitation.id();
    this.empreinte = invitation.empreinte();
    this.numeroSiret = invitation.numeroSiret();
    this.telephone = invitation.telephone();
    this.nomAffichage = invitation.nomAffichage();
    this.villeIntervention = invitation.villeIntervention();
    this.specialiteId = invitation.specialiteId();
    this.expireLe = invitation.expireLe();
  }

  InvitationArtisan versDomaine() {
    return new InvitationArtisan(
        id,
        empreinte,
        numeroSiret,
        telephone,
        nomAffichage,
        villeIntervention,
        specialiteId,
        expireLe);
  }
}
