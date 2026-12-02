package fr.bahi27.application.request;

import java.io.InputStream;

/** Fichier pret a etre renvoye : le type vient du controle du contenu fait a l'envoi. */
public record FichierTelecharge(
    String nomFichier, String typeMime, long tailleOctets, InputStream contenu) {}
