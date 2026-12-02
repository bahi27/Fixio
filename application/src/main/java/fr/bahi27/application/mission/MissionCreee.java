package fr.bahi27.application.mission;

import fr.bahi27.application.request.OffreAcceptee;
import fr.bahi27.domain.mission.Mission;

/** Offre acceptee et mission creee dans la meme transaction. */
public record MissionCreee(OffreAcceptee offre, Mission mission) {}
