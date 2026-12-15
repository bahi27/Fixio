# 003. Commission en pourcentage entier, arrondie au profit de l'artisan

**Contexte.** La plateforme garde une part de chaque versement, en centimes exacts.

**Choix.** `BAHI27_COMMISSION_POURCENTAGE`, entier de 0 à 99. `commission = brut × taux / 100` en
division entière : 10 % de 99,99 € font 9,99 €, l'artisan reçoit 90,00 €. Le montant est
enregistré à la confirmation de fin : changer le taux ne modifie aucun versement déjà prévu.

**Écarté.** Les taux à virgule, par artisan ou par métier : aucun besoin aujourd'hui.

**Conséquences.**
- Les frais Stripe sont pris sur la commission : sur un petit montant, la plateforme peut perdre.
- La commission n'est pas annoncée avant la mission. Le juriste doit dire où l'afficher.
