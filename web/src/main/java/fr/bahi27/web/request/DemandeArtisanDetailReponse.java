package fr.bahi27.web.request;

import java.util.List;

/** Detail d'une demande pour un artisan : la demande et la description de ses photos. */
public record DemandeArtisanDetailReponse(
    DemandeArtisanReponse demande, List<PieceJointeReponse> piecesJointes) {}
