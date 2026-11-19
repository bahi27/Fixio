package fr.bahi27.app.configuration;

import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Declare les entites et les repositories JPA du module persistence : ils sont hors du package de
 * la classe principale, donc invisibles par defaut.
 */
@Configuration
@EntityScan(basePackages = "fr.bahi27.persistence")
@EnableJpaRepositories(basePackages = "fr.bahi27.persistence")
public class JpaConfiguration {}
