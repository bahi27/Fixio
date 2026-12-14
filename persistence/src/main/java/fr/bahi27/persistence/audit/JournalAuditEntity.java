package fr.bahi27.persistence.audit;

import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.CibleAudit;
import fr.bahi27.domain.common.EvenementAudit;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.Immutable;

/** Ligne du journal : Hibernate ne l'ecrit qu'a l'insertion ({@link Immutable}). */
@Entity
@Immutable
@Table(name = "journal_audit")
public class JournalAuditEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "acteur_id", updatable = false)
  private Long acteurId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, updatable = false)
  private ActionAudit action;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, updatable = false)
  private CibleAudit cible;

  @Column(name = "cible_id", updatable = false)
  private Long cibleId;

  @Column(updatable = false)
  private String detail;

  @Column(name = "adresse_ip", updatable = false)
  private String adresseIp;

  @Column(name = "cree_le", nullable = false, updatable = false)
  private Instant creeLe;

  protected JournalAuditEntity() {
    // requis par JPA
  }

  static JournalAuditEntity depuis(EvenementAudit evenement) {
    JournalAuditEntity entite = new JournalAuditEntity();
    entite.acteurId = evenement.acteurId();
    entite.action = evenement.action();
    entite.cible = evenement.cible();
    entite.cibleId = evenement.cibleId();
    entite.detail = evenement.detail();
    entite.adresseIp = evenement.adresseIp();
    entite.creeLe = evenement.creeLe();
    return entite;
  }

  EvenementAudit versDomaine() {
    return new EvenementAudit(id, acteurId, action, cibleId, detail, adresseIp, creeLe);
  }
}
