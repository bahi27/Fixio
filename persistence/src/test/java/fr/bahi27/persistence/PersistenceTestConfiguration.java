package fr.bahi27.persistence;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;

/** Point d'entree Spring minimal pour les tests du module persistence. */
@SpringBootConfiguration
@EnableAutoConfiguration
@ComponentScan(basePackages = "fr.bahi27.persistence")
public class PersistenceTestConfiguration {}
