# 012. Ne promettre que ce que le code fait

**Contexte.** L'accueil et `/securite` disent pourquoi faire confiance au site. Une promesse fausse
tromperait les clients.

**Choix.** Chaque phrase de `front/src/textes/fr.ts` a été comparée au code : entreprise fermée refusée et
accord de l'équipe (`ProfilArtisan`), argent versé après la fin confirmée (`TransfertArtisan`), adresse
montrée au seul artisan choisi, pendant la mission, photos réécrites sans localisation, export et
suppression du compte. Ni chiffre, ni garantie, ni « 100 % ».

**Écarté.** « Chaque artisan est contrôlé automatiquement » : si l'annuaire ne répond pas, c'est l'équipe
qui décide. « Toutes les missions se paient en ligne » : ce paiement peut être coupé.

**Conséquences.** La phrase sur les fichiers dangereux n'est vraie que si l'antivirus est actif : il l'est
dans `deploiement/docker-compose.prod.exemple.yml`. Qui retire une de ces fonctions retire aussi sa phrase.
