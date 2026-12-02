package fr.bahi27.application.mission;

import fr.bahi27.application.request.Attribution;
import fr.bahi27.domain.mission.Mission;

/** Mission et l'attribution dont se deduisent son client et son artisan. */
record MissionAttribuee(Mission mission, Attribution attribution) {}
