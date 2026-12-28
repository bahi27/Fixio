import { useQuery } from '@tanstack/react-query';
import { z } from 'zod';
import { choisirPreferences, lirePreferences } from '../api/echanges';
import type { Preferences } from '../api/schemas';
import { textes } from '../textes';
import { useAnnoncer } from './annonce';
import { Donnees } from './Donnees';
import { Formulaire } from './Formulaire';
import { useFormulaire } from './useFormulaire';
import { useSectionVisee } from './useSectionVisee';

const { monCompte: t } = textes;

/** Une case non cochée n'est pas envoyée par le navigateur : absente veut dire non. */
const cochee = z
  .string()
  .optional()
  .transform((valeur) => valeur === 'on');
const schemaChoix = z.object({ offres: cochee, messages: cochee, missions: cochee });

const CASES: [keyof Preferences, string][] = [
  ['offres', t.emailsOffres],
  ['messages', t.emailsMessages],
  ['missions', t.emailsMissions],
];

export function PreferencesEmails() {
  const requete = useQuery({ queryKey: ['preferences'], queryFn: lirePreferences });
  return (
    <section id="emails" aria-labelledby="titre-emails" className="carte">
      <h2 id="titre-emails" ref={useSectionVisee('emails')} tabIndex={-1}>
        {t.emailsTitre}
      </h2>
      <p>{t.emailsAide}</p>
      <Donnees requete={requete}>{(lues) => <Choix preferences={lues} />}</Donnees>
    </section>
  );
}

function Choix({ preferences }: { preferences: Preferences }) {
  const annoncer = useAnnoncer();
  const etat = useFormulaire(schemaChoix, async (choix) => {
    await choisirPreferences(choix);
    annoncer(t.enregistre);
  });
  return (
    <Formulaire etat={etat} envoi={t.enregistrer} toutFacultatif>
      <fieldset className="cases">
        <legend className="visuellement-cache">{t.emailsTitre}</legend>
        {CASES.map(([nom, libelle]) => (
          <label key={nom} className="case">
            <input type="checkbox" name={nom} defaultChecked={preferences[nom]} />
            {libelle}
          </label>
        ))}
      </fieldset>
    </Formulaire>
  );
}
