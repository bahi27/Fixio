# Captures d'écran : refonte visuelle du site

Mêmes pages, mêmes données, avant et après la refonte. Ordinateur en 1280 px de large, téléphone en
390 px. Chaque image montre la page entière.

| Écran | Avant | Après |
| --- | --- | --- |
| Accueil (visiteur) | [avant](avant/01-accueil.png) | [après](apres/01-accueil.png) |
| Accueil, téléphone | [avant](avant/01-accueil-mobile.png) | [après](apres/01-accueil-mobile.png) |
| Connexion | [avant](avant/02-connexion.png) | [après](apres/02-connexion.png) |
| Inscription | [avant](avant/03-inscription.png) | [après](apres/03-inscription.png) |
| Accueil (client) | [avant](avant/04-accueil-client.png) | [après](apres/04-accueil-client.png) |
| Mes demandes | [avant](avant/05-mes-demandes.png) | [après](apres/05-mes-demandes.png) |
| Mes demandes, téléphone | [avant](avant/05-mes-demandes-mobile.png) | [après](apres/05-mes-demandes-mobile.png) |
| Nouvelle demande | [avant](avant/06-nouvelle-demande.png) | [après](apres/06-nouvelle-demande.png) |
| Demande et offres reçues | [avant](avant/07-demande-et-offres.png) | [après](apres/07-demande-et-offres.png) |
| Demande et offres, téléphone | [avant](avant/07-demande-et-offres-mobile.png) | [après](apres/07-demande-et-offres-mobile.png) |
| Demande en brouillon | [avant](avant/08-demande-brouillon.png) | [après](apres/08-demande-brouillon.png) |
| Missions (client) | [avant](avant/09-missions-client.png) | [après](apres/09-missions-client.png) |
| Mission (client) | [avant](avant/10-mission-client.png) | [après](apres/10-mission-client.png) |
| Demandes disponibles (artisan) | [avant](avant/11-demandes-disponibles.png) | [après](apres/11-demandes-disponibles.png) |
| Demande et formulaire d’offre (artisan) | [avant](avant/12-demande-artisan.png) | [après](apres/12-demande-artisan.png) |
| Mes offres (artisan) | [avant](avant/13-mes-offres.png) | [après](apres/13-mes-offres.png) |
| Mission (artisan) | [avant](avant/14-mission-artisan.png) | [après](apres/14-mission-artisan.png) |
| Profil artisan | [avant](avant/15-profil-artisan.png) | [après](apres/15-profil-artisan.png) |
| Artisans à vérifier (administrateur) | [avant](avant/16-artisans-a-verifier.png) | [après](apres/16-artisans-a-verifier.png) |

## Refaire les captures

Le serveur doit tourner sur une base de développement **jetable** : le script y crée des comptes,
des demandes, des offres et une mission (voir « Tester le site » dans le README).

```bash
cd front
CAPTURES=apres npm run captures            # toutes les pages, dans docs/captures/apres
CAPTURES=essai ECRANS=05 npm run captures  # seulement les écrans dont le nom contient « 05 »
CAPTURES_SITE=http://localhost:5174 FIXIO_API=http://localhost:8091 npm run captures
                                           # autre port, si 5173 est pris par npm run dev
```

Les captures de la phase 9 (écarts corrigés après la première refonte) sont dans
[`phase-9/`](phase-9/README.md).

Le script attend 8 secondes entre deux pages d'un même compte : le serveur accepte 120 requêtes
par minute et par compte.

## À savoir pour les lire

- Les images ont été prises dans le conteneur Playwright (Linux). Sa seule police système n'a pas
  de graisse grasse : les titres y paraissent moins gras que sur un poste réel (Segoe UI, San
  Francisco, Roboto).
- Les boutons de choix de fichier et les champs de date suivent la langue du navigateur : ils
  sont en anglais dans ce conteneur.
- Les photos des demandes sont des dessins faits pour l'occasion.
