# 010. Identité « Coup de Pro » : brique, logo, police des titres

**Contexte.** Le produit prend un nouveau nom, un logo et sa couleur ; le bleu de la décision 009 le
faisait ressembler à ses concurrents.

**Choix.** Brique `#C2410C`, défini dans `front/src/styles/tokens.css` ; le vert reste réservé aux
réussites. Titres et logo en Plus Jakarta Sans (licence OFL), servie par le site ; le corps reste en
police système. Les icônes PNG sont le rendu de `front/public/favicon.svg` par Chromium.

**Écarté.** Google Fonts (appel externe, interdit par la CSP) ; un outil d'images en dépendance, pour
trois fichiers.

**Conséquences.** La brique est proche du rouge : une erreur a toujours une icône et un texte. La
couleur est aussi écrite dans l'en-tête des e-mails ; un test échoue si elle y diffère, ou si une
couleur est écrite dans `front/src` ailleurs que dans `tokens.css`.
