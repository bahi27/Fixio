package fr.bahi27.domain.user;

import java.util.List;
import java.util.Optional;

public interface AdresseRepository {

  /** Adresses visibles par leur proprietaire : jamais celles qu'il a supprimees. */
  List<Adresse> trouverParUtilisateur(Long utilisateurId);

  /** Rend aussi une adresse supprimee : a l'appelant de verifier le proprietaire et l'usage. */
  /** Adresses supprimees comprises : l'anonymisation du compte efface aussi leur rue. */
  List<Adresse> trouverToutesParUtilisateur(Long utilisateurId);

  Optional<Adresse> trouverParId(Long id);

  Adresse sauvegarder(Adresse adresse);
}
