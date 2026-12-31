# Décisions d'architecture

Une décision par fichier, en 15 lignes au plus : contexte, choix, alternatives écartées,
conséquences. Une décision qui change donne un nouveau fichier ; l'ancien le signale.

| N° | Décision |
| --- | --- |
| [001](001-stripe-par-http.md) | Appeler Stripe par HTTP, sans bibliothèque |
| [002](002-comptes-express-et-transferts-separes.md) | Comptes Accounts v2, paiements et transferts séparés |
| [003](003-commission-en-pourcentage-entier.md) | Commission en pourcentage entier, arrondie au profit de l'artisan |
| [004](004-un-seul-transfert-par-mission.md) | Un seul transfert par mission, même après une panne |
| [005](005-remboursement-et-litige.md) | Remboursements et litiges autour du versement |
| [006](006-webhooks-a-deux-secrets.md) | Une adresse de webhook, deux secrets |
| [007](007-index-mesures.md) | Index PostgreSQL choisis après mesure |
| [008](008-nom-du-produit-et-nom-de-code.md) | Nom du produit séparé du nom de code |
| [009](009-couleur-principale.md) | Couleur principale : un bleu vif (remplacée par la 010) |
| [010](010-identite-coup-de-pro.md) | Identité « Coup de Pro » : brique, logo, police des titres |
| [011](011-gabarit-des-pages-de-detail.md) | Un seul gabarit pour les pages de détail (remplacée par la 013) |
| [012](012-promesses-de-securite.md) | Ne promettre que ce que le code fait |
| [013](013-pages-de-detail-en-un-seul-fil.md) | Pages de détail en un seul fil |
| [014](014-paiement-direct.md) | Paiement direct entre client et artisan, sans le site |
| [015](015-metiers-generaux.md) | Métiers généraux : un artisan voit toute sa catégorie |
| [016](016-invitation-artisan-par-sms.md) | Inviter un artisan par un lien envoyé par SMS |
| [017](017-distance-de-100-km.md) | Un artisan voit les demandes à moins de 100 km de sa ville |
