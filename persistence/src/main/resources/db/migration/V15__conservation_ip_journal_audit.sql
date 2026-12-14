-- V15 : duree de conservation des adresses IP du journal d'audit (RGPD).
-- Le journal reste en ajout seulement, avec une seule exception : une adresse IP peut devenir
-- nulle, sans que rien d'autre ne change dans la ligne. Effacement et vidage restent refuses.

CREATE OR REPLACE FUNCTION journal_audit_ajout_seulement() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'UPDATE'
        AND OLD.adresse_ip IS NOT NULL
        AND NEW.adresse_ip IS NULL
        AND NEW.id = OLD.id
        AND NEW.acteur_id IS NOT DISTINCT FROM OLD.acteur_id
        AND NEW.action = OLD.action
        AND NEW.cible = OLD.cible
        AND NEW.cible_id IS NOT DISTINCT FROM OLD.cible_id
        AND NEW.detail IS NOT DISTINCT FROM OLD.detail
        AND NEW.cree_le = OLD.cree_le THEN
        RETURN NEW;
    END IF;
    RAISE EXCEPTION 'journal_audit est en ajout seulement';
END;
$$;
