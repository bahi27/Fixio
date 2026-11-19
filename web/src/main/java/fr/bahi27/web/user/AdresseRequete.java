package fr.bahi27.web.user;

import fr.bahi27.application.user.AdresseCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Corps de la requete de creation d'une adresse. */
public record AdresseRequete(
    @NotBlank(message = "La rue est obligatoire") @Size(max = 200) String rue,
    @NotBlank(message = "Le code postal est obligatoire") @Size(max = 20) String codePostal,
    @NotBlank(message = "La ville est obligatoire") @Size(max = 100) String ville,
    @NotBlank(message = "Le pays est obligatoire") @Size(max = 100) String pays,
    boolean parDefaut) {

  public AdresseCommand versCommande() {
    return new AdresseCommand(rue, codePostal, ville, pays, parDefaut);
  }
}
