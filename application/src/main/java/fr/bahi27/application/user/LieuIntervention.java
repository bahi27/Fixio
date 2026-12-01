package fr.bahi27.application.user;

/** Partie d'une adresse que d'autres modules peuvent copier : jamais la rue ni le pays. */
public record LieuIntervention(Long adresseId, String codePostal, String ville) {}
