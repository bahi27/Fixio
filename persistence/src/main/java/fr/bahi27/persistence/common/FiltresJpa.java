package fr.bahi27.persistence.common;

import org.springframework.data.jpa.domain.Specification;

/** Criteres facultatifs des listes d'administration : un critere absent ne filtre rien. */
public final class FiltresJpa {

  private FiltresJpa() {}

  public static <T> Specification<T> egal(String attribut, Object valeur) {
    if (valeur == null) {
      return Specification.unrestricted();
    }
    return (racine, requete, criteres) -> criteres.equal(racine.get(attribut), valeur);
  }

  /** Vrai : l'attribut est renseigne ; faux : il est vide ; absent : aucun filtre. */
  public static <T> Specification<T> renseigne(String attribut, Boolean valeur) {
    if (valeur == null) {
      return Specification.unrestricted();
    }
    return (racine, requete, criteres) ->
        valeur ? criteres.isNotNull(racine.get(attribut)) : criteres.isNull(racine.get(attribut));
  }
}
