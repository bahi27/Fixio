# Phase 5a (v2) : fermer et protéger

Les règles permanentes (Git, tests, économie, honnêteté) sont dans AGENTS.md.
Branche : `phase-5a`. Préfixe de commit : `(securite)`. Cette version remplace la v1.
Autonome : AUCUN arrêt pour question, les décisions sont déjà prises ci-dessous.

## Décisions déjà prises (ne pas redemander)
- Front et API servis sous la MÊME origine derrière un reverse proxy. CORS : liste blanche d'origines via variable d'environnement, jamais `*`.
- Authentification web par cookie (voir phase 6). Cette phase prépare : en-têtes, HTTPS, limitation de débit, quotas, images.
- Limitation de débit : port `LimiteurDebit` dans domain, implémentation en mémoire dans web (une seule instance, à documenter). Défauts : connexion 5 essais/min/IP, création de compte 5/heure/IP, API 120 requêtes/min/utilisateur.
- Quotas : 20 demandes ouvertes par client, 50 offres en cours par artisan, 5 photos par demande, 5 Mo par photo.
- Images : JPEG, PNG, WebP, type vérifié sur le contenu, EXIF/GPS supprimés par ré-encodage ImageIO.

## Préparation
1. Audit : `git status`, `git tag`, `mvn -q clean verify`. Si main n'a pas le tag `phase-4-terminee` ou si le build est rouge : répondre `BLOQUÉ` avec la raison et s'arrêter.
2. Créer la branche `phase-5a` depuis main.

## Chantier 1 : production fermée par défaut
1. Variables obligatoires en prod, sans valeur par défaut : URL, utilisateur et mot de passe de la base, origines autorisées, identifiants ADMIN initial. Variable manquante : échec du démarrage avec un message clair en français nommant la variable.
2. Actuator : `health` seulement. Swagger : fermé sans profil et en prod, ouvert seulement en `dev`.
3. HTTPS : confiance aux `X-Forwarded-*` du proxy, HSTS en prod.
4. ADMIN créé uniquement depuis les variables d'environnement.
5. Scan des secrets dans l'historique Git (gitleaks en CI), résultat dans le rapport.
6. Écrire `docs/mise-en-production.md` : variables, ordre de démarrage, ce que l'humain fait à la main (hébergement, domaine, TLS, reverse proxy, sauvegardes de base testées).

## Chantier 2 : défense
1. En-têtes : CSP stricte (`default-src 'self'`), `X-Content-Type-Options`, `Referrer-Policy`, `Permissions-Policy`, `frame-ancestors 'none'`.
2. CORS : liste blanche de la configuration.
3. Limitation de débit et quotas ci-dessus, réponse 429 avec `Retry-After`.
4. Images : validation du contenu, taille, nombre, suppression EXIF/GPS.
5. Un test par règle (en-têtes, 429, quota, image invalide, EXIF supprimé, démarrage prod sans variable). Les tests n'imposent aucune config que le vrai lancement n'utilise pas.

## Fin de phase
- JaCoCo 80 % lignes / 70 % branches par module, ArchUnit et Spotless verts.
- Parité CI : reproduire le build dans `maven:3.9-eclipse-temurin-21`, sinon le dire.
- Lancement réel en dev, puis en prod avec et sans variables.
- Mettre à jour PLAN.md et docs. Ne pas toucher à main.

## Rapport final
Fait / pas fait, écarts, commandes de vérification à la main, risques restants.
