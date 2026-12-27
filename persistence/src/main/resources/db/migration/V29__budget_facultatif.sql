-- Un seul budget, facultatif : le formulaire envoie la meme valeur en minimum et en maximum, ou
-- rien. Les demandes existantes gardent leur fourchette. La contrainte ck_demande_budget reste :
-- elle laisse passer deux valeurs nulles.
ALTER TABLE demande ALTER COLUMN budget_min_centimes DROP NOT NULL;
ALTER TABLE demande ALTER COLUMN budget_max_centimes DROP NOT NULL;
