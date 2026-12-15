# web

L'API HTTP : contrôleurs, formats d'entrée (`…Requete`) et de sortie (`…Reponse`). Aucune règle du
métier ici : un contrôleur valide le format, appelle un service de `application` et traduit le résultat.

- `common` : format unique des erreurs (`GlobalExceptionHandler`), pagination, cookie de session,
  limitation de débit.
- Erreurs : 400 règle ou format, 401 sans session, 403 mauvais rôle, 404 absent ou à quelqu'un
  d'autre, 409 modifié entre-temps, 429 trop de requêtes. Jamais de détail technique dans la réponse.

**Lancer** : avec `app`. Liste des routes : http://localhost:8080/swagger-ui.html.

**Tester** : `mvn -q -pl web -am verify` (sans Docker). Les tests de bout en bout sont dans `app`.

**Ajouter une route** : la méthode dans le contrôleur du domaine, sa description Swagger dans
`app/…/configuration/Documentation…`, et un test d'intégration dans `app` : cas normal, sans session,
mauvais rôle, ressource d'un autre. Une réponse ne contient que les champs utiles au rôle qui la lit.
