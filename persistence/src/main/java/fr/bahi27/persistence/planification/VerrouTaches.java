package fr.bahi27.persistence.planification;

import java.lang.management.ManagementFactory;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Bail des taches planifiees, partage par les instances : une seule instance execute une tache par
 * periode. Le bail n'est jamais rendu, il expire : une autre instance ne relance donc pas la tache
 * juste apres. Une seule requete atomique, sans transaction applicative.
 */
@Repository
public class VerrouTaches {

  private static final String PRENDRE =
      """
      INSERT INTO verrou_tache (nom, jusqua, instance) VALUES (:nom, :jusqua, :instance)
      ON CONFLICT (nom) DO UPDATE SET jusqua = EXCLUDED.jusqua, instance = EXCLUDED.instance
      WHERE verrou_tache.jusqua <= :maintenant
      """;

  private final JdbcClient jdbc;
  private final Clock horloge;
  private final String instance;

  @Autowired
  public VerrouTaches(JdbcClient jdbc) {
    this(jdbc, Clock.systemUTC(), ManagementFactory.getRuntimeMXBean().getName());
  }

  VerrouTaches(JdbcClient jdbc, Clock horloge, String instance) {
    this.jdbc = jdbc;
    this.horloge = horloge;
    this.instance = instance;
  }

  /** Rend vrai si cette instance obtient le bail de la tache pour la duree donnee. */
  public boolean prendre(String nom, Duration duree) {
    Instant maintenant = horloge.instant();
    return jdbc.sql(PRENDRE)
            .param("nom", nom)
            .param("jusqua", maintenant.plus(duree).atOffset(ZoneOffset.UTC))
            .param("instance", instance)
            .param("maintenant", maintenant.atOffset(ZoneOffset.UTC))
            .update()
        == 1;
  }
}
