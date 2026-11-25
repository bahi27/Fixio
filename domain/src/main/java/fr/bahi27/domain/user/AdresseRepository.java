package fr.bahi27.domain.user;

import java.util.List;

public interface AdresseRepository {

  List<Adresse> trouverParUtilisateur(Long utilisateurId);

  Adresse sauvegarder(Adresse adresse);

  void supprimer(Long id);
}
