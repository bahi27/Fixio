# 013. Pages de détail en un seul fil

**Contexte.** Le gabarit de la décision 011 cachait des sections derrière un sommaire et un menu
d'actions. Il fallait chercher.

**Choix.** Une colonne, toujours dans le même ordre : retour, titre, statut, « Prochaine étape » avec un
bouton au plus, « Résumé » de 4 à 6 lignes, sections, « Historique » replié. Pour chaque rôle et chaque
statut, la phrase et le bouton sont dans un seul fichier, `front/src/composants/prochaineEtape.ts`.

**Écarté.** Les onglets et le menu « Autres actions » ; une phrase calculée par chaque page.

**Conséquences.** Un statut nouveau ne compile pas tant que sa prochaine étape n'est pas écrite. Une action
secondaire est en bas de sa section, avec une confirmation si elle est définitive.
