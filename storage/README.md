# storage

Les fichiers envoyés (photos des demandes, documents des artisans) et leur analyse antivirus.

- `LocalFileStorage` écrit sur le disque, sous un nom aléatoire. Le nom d'origine ne sert qu'à
  l'affichage.
- `AntivirusClamav` interroge ClamAV avant chaque écriture. `AntivirusInactif` le remplace quand
  `BAHI27_ANTIVIRUS_MODE=inactif`.

**Lancer** : avec `app`. Dossier : `BAHI27_STOCKAGE_DOSSIER`. Antivirus en développement :
`docker compose --profile antivirus up -d`.

**Tester** : `mvn -q -pl storage -am verify` (sans Docker).

**Ajouter un autre stockage** (par exemple un stockage objet) : une nouvelle classe qui implémente
`FileStorage`, choisie dans `app/…/configuration/StockageConfiguration`.
