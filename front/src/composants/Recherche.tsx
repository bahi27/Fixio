import type { FormEvent } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { textes } from '../textes';
import { Icone } from './Icone';

const { recherche: t } = textes;

/** Recherche d'un métier dans le catalogue. Le résultat mène au formulaire de demande. */
export function Recherche({ grande = false }: { grande?: boolean }) {
  const soumettre = useSoumission();
  const id = grande ? 'recherche-accueil' : 'recherche';
  const classe = grande ? 'recherche recherche-grande' : 'recherche';
  return (
    <form role="search" className={classe} onSubmit={soumettre}>
      <label htmlFor={id} className="visuellement-cache">
        {t.etiquette}
      </label>
      <Icone nom="recherche" />
      <Saisie id={id} exemple={grande ? t.exemple : t.exempleCourt} />
      <button
        type="submit"
        className={grande ? 'bouton bouton-principal' : 'bouton bouton-discret'}
      >
        {grande ? t.bouton : <Icone nom="fleche" titre={t.bouton} />}
      </button>
    </form>
  );
}

function useSoumission() {
  const naviguer = useNavigate();
  return (evenement: FormEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const saisi = String(new FormData(evenement.currentTarget).get('q') ?? '').trim();
    void naviguer(`/recherche?q=${encodeURIComponent(saisi)}`);
  };
}

/** Reprend la recherche en cours, et repart à neuf quand elle change. */
function Saisie({ id, exemple }: { id: string; exemple: string }) {
  const texte = useSearchParams()[0].get('q') ?? '';
  return (
    <input key={texte} id={id} name="q" type="search" placeholder={exemple} defaultValue={texte} />
  );
}
