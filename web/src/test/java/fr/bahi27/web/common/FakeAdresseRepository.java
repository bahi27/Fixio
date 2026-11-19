package fr.bahi27.web.common;

import fr.bahi27.domain.user.Adresse;
import fr.bahi27.domain.user.AdresseRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Faux depot en memoire pour les tests du module web. */
public class FakeAdresseRepository implements AdresseRepository {

  private final Map<Long, Adresse> adresses = new LinkedHashMap<>();
  private long prochainId = 1L;

  @Override
  public List<Adresse> trouverParUtilisateur(Long utilisateurId) {
    List<Adresse> resultat = new ArrayList<>();
    for (Adresse adresse : adresses.values()) {
      if (adresse.getUtilisateurId().equals(utilisateurId)) {
        resultat.add(adresse);
      }
    }
    return resultat;
  }

  @Override
  public Adresse sauvegarder(Adresse adresse) {
    Long id = adresse.getId() != null ? adresse.getId() : prochainId++;
    Adresse enregistree =
        new Adresse(
            id,
            adresse.getUtilisateurId(),
            adresse.getRue(),
            adresse.getCodePostal(),
            adresse.getVille(),
            adresse.getPays(),
            adresse.estParDefaut(),
            adresse.getCreeLe(),
            adresse.getModifieLe());
    adresses.put(id, enregistree);
    return enregistree;
  }

  @Override
  public void supprimer(Long id) {
    adresses.remove(id);
  }
}
