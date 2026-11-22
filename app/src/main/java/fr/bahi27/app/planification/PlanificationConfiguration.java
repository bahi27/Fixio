package fr.bahi27.app.planification;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Active les taches planifiees (nettoyage des jetons). */
@Configuration
@EnableScheduling
public class PlanificationConfiguration {}
