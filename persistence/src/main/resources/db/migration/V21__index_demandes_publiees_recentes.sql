-- V21 : liste des demandes publiees vue par les artisans, la plus frequente du site.
-- Mesure sur 200 000 demandes (docs/index-postgresql.md) : 18,8 ms -> 0,3 ms pour la premiere
-- page. L'index donne directement l'ordre d'affichage ; le filtre sur les specialites se fait
-- en parcourant les plus recentes.
CREATE INDEX idx_demande_publiees_recentes ON demande (cree_le DESC, id DESC)
    WHERE statut = 'PUBLIEE' AND masquee_le IS NULL;
