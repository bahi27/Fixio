# 017. Demandes à moins de 100 km

**Contexte.** Seuls les artisans de la même ville étaient prévenus ; sans limite, ils le seraient de
toute la France.

**Choix.** Un artisan voit une demande, et en est prévenu, à moins de 100 km environ de sa ville, à vol
d'oiseau. `CommunesDeFrance` compare sa ville aux codes postaux de `communes.csv` (geo.api.gouv.fr,
Licence Ouverte, extrait du 2026-12-31). La distance se change en un seul endroit : `DISTANCE_MAX_KM`.

**Écarté.** Appeler un service de cartes à chaque demande (panne, données envoyées dehors) ; demander
le code postal aux artisans déjà inscrits.

**Conséquences.** Une ville inconnue ou mal écrite ne limite rien. Si plusieurs communes portent le même
nom, être proche de l'une d'elles suffit.
