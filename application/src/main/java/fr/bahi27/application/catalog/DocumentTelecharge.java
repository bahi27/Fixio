package fr.bahi27.application.catalog;

import java.io.InputStream;

/** Document pret a etre renvoye a l'administrateur : le type vient du controle a l'envoi. */
public record DocumentTelecharge(
    String nomFichier, String typeMime, long tailleOctets, InputStream contenu) {}
