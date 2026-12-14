package fr.bahi27.app.planification;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Active les taches planifiees (nettoyage des jetons, expiration des offres, purge des documents).
 */
@Configuration
@EnableScheduling
public class PlanificationConfiguration {}
