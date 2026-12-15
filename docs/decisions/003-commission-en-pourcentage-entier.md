# 003. Commission en pourcentage entier, arrondie au profit de l'artisan

**Décision.**
- `BAHI27_COMMISSION_POURCENTAGE` est un entier de 0 à 99, 10 par défaut. Toute autre
  valeur empêche le démarrage.
- `commission = brut × pourcentage / 100`, en centimes et en division entière : le reste
  va à l'artisan. `net = brut − commission`.
- Le montant est calculé et enregistré **à la libération**. Changer la variable ne
  modifie aucun versement déjà prévu.

| Brut | Taux | Commission | Net |
| --- | --- | --- | --- |
| 120,00 € | 10 % | 12,00 € | 108,00 € |
| 99,99 € | 10 % | 9,99 € (9,999 arrondi en dessous) | 90,00 € |
| 0,05 € | 10 % | 0,00 € | 0,05 € |

**Conséquences.**
- Pas de taux à virgule (12,5 %) ni de taux par artisan ou par métier.
- Les frais Stripe se prélèvent sur la part de la plateforme : avec une petite commission
  et un petit montant, elle peut perdre de l'argent.
- La commission n'est montrée ni au client ni à l'artisan **avant** la mission. Le
  juriste doit dire où l'annoncer.
