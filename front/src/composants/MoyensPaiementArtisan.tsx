import { z } from 'zod';
import { choisirMoyensPaiement } from '../api/artisan';
import { schemaMoyenPaiement } from '../api/schemas';
import type { MoyenPaiement } from '../api/schemas';
import { textes } from '../textes';
import { useAnnoncer } from './annonce';
import { useFermerLigne } from './fermetureLigne';
import { Formulaire } from './Formulaire';
import { useFormulaire } from './useFormulaire';

const { paiementDirect: t } = textes;
const MOYENS = schemaMoyenPaiement.options;

/** Une case non cochée n'est pas envoyée par le navigateur : on garde les noms des cases cochées. */
const schemaChoix = z
  .record(z.string(), z.unknown())
  .transform((cases) => MOYENS.filter((moyen) => cases[moyen] === 'on'));

/** Le client paie l'artisan directement : il voit ces moyens sur chaque offre. */
export function MoyensPaiementArtisan({ choisis }: { choisis: MoyenPaiement[] }) {
  const annoncer = useAnnoncer();
  const fermer = useFermerLigne();
  const etat = useFormulaire(schemaChoix, async (moyens) => {
    await choisirMoyensPaiement(moyens);
    annoncer(t.enregistres);
    fermer();
  });
  return (
    <>
      <p className="discret">{t.profilAide}</p>
      <Formulaire etat={etat} envoi={t.enregistrer} apparence="secondaire" toutFacultatif>
        <Cases choisis={choisis} />
      </Formulaire>
    </>
  );
}

const Cases = ({ choisis }: { choisis: MoyenPaiement[] }) => (
  <fieldset className="cases">
    <legend className="visuellement-cache">{t.profilTitre}</legend>
    {MOYENS.map((moyen) => (
      <label key={moyen} className="case">
        <input type="checkbox" name={moyen} defaultChecked={choisis.includes(moyen)} />
        {t.moyens[moyen]}
      </label>
    ))}
  </fieldset>
);
