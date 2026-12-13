-- V10 : journal d'audit des actions sensibles, en ajout seulement.

CREATE TABLE journal_audit (
    id BIGSERIAL PRIMARY KEY,
    -- Nul pour une tache automatique. Pas de cle etrangere : le journal survit aux comptes.
    acteur_id BIGINT,
    action VARCHAR(40) NOT NULL,
    cible VARCHAR(30) NOT NULL,
    cible_id BIGINT,
    -- Texte court choisi par le code (motif) : jamais de mot de passe ni de jeton.
    detail VARCHAR(500),
    adresse_ip VARCHAR(45),
    cree_le TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_journal_audit_date ON journal_audit (cree_le DESC, id DESC);
CREATE INDEX idx_journal_audit_cible ON journal_audit (cible, cible_id);
CREATE INDEX idx_journal_audit_acteur ON journal_audit (acteur_id, cree_le DESC);

-- La base refuse elle-meme toute modification et tout effacement, meme hors de l'application.
CREATE FUNCTION journal_audit_ajout_seulement() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'journal_audit est en ajout seulement';
END;
$$;

CREATE TRIGGER journal_audit_sans_modification
    BEFORE UPDATE OR DELETE ON journal_audit
    FOR EACH ROW EXECUTE FUNCTION journal_audit_ajout_seulement();

CREATE TRIGGER journal_audit_sans_vidage
    BEFORE TRUNCATE ON journal_audit
    FOR EACH STATEMENT EXECUTE FUNCTION journal_audit_ajout_seulement();
