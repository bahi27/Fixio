import type { FormEvent } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { textes } from '../textes';
import { Icone } from './Icone';

const { recherche: t } = textes;

/** Recherche d'un métier dans le catalogue. Le résultat mène au formulaire de demande. */
export function Recherche() {
  return (
    <form role="search" className="recherche" onSubmit={useSoumission()}>
      <label htmlFor="recherche" className="visuellement-cache">
        {t.etiquette}
      </label>
      <Icone nom="recherche" />
      <Saisie />
      <button type="submit" className="bouton bouton-discret">
        <Icone nom="fleche" titre={t.bouton} />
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
function Saisie() {
  const texte = useSearchParams()[0].get('q') ?? '';
  return (
    <input
      key={texte}
      id="recherche"
      name="q"
      type="search"
      placeholder={t.exemple}
      defaultValue={texte}
    />
  );
}
