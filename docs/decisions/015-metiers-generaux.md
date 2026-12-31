# 015. Métiers généraux

**Contexte.** Choisir un métier précis (« Fuite d'eau ») était long, et un artisan ne voyait pas
les demandes d'un métier voisin. Demandes, offres et profils existants pointent vers ces métiers.

**Choix.** Colonne `specialite.generale` et un métier général par catégorie, du même nom (V26 ;
`CatalogueService.creerCategorie` pour les suivantes). Le formulaire ne propose que ceux-là.
LA règle, dans `ProfilArtisanService.metiersVisibles` : un artisan voit les demandes de tous les
métiers des catégories des siens. Liste, détail et offre passent par `HabilitationArtisan`.
Une demande « Autre » va à tous
les artisans ayant au moins un métier ; sans métier, on ne voit rien. Distance : décision 017.

**Écarté.** Supprimer les métiers précis (casse les données) ; mettre la catégorie sur la demande.

**Conséquences.** Les anciennes demandes gardent leur métier précis. Le serveur accepte encore un
métier précis : seul le formulaire se limite aux métiers généraux.
