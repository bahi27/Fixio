import { useEffect, useMemo, useRef, useState } from 'react';
import type { FormEvent, ReactNode, RefObject } from 'react';
import type { z } from 'zod';
import { textes } from '../textes';
import { Bouton } from './Bouton';
import { MentionObligatoire } from './Etiquette';
import { Icone } from './Icone';
import { ResumeErreurs } from './ResumeErreurs';
import { ContexteErreurs, erreursParChamp, lireChamps } from './useFormulaire';
import type { EtatFormulaire, Erreurs } from './useFormulaire';

const { commun: t } = textes;

export interface EtapeFormulaire {
  titre: string;
  /** Les champs de l'étape : « Continuer » ne vérifie qu'eux. */
  schema: z.ZodObject;
  contenu: ReactNode;
  /** Ce qui vient ensuite, sous le bouton : « Ensuite : la date et votre adresse. » */
  suite?: string;
}

interface Proprietes {
  etat: EtatFormulaire;
  etapes: EtapeFormulaire[];
  envoi: string;
}

/**
 * Un seul formulaire, une étape visible à la fois. Les autres restent dans la page, cachées : revenir
 * en arrière ne perd rien, pas même les photos choisies. Le dernier bouton envoie le tout.
 */
export function FormulaireEnEtapes({ etat, etapes, envoi }: Proprietes) {
  const formulaire = useRef<HTMLFormElement>(null);
  const navigation = useNavigationEtapes(etapes, etat.erreurs, formulaire);
  const { rang, dernier, erreurs } = navigation;
  const visibles = useMemo(() => filtrer(erreurs, etapes[rang]), [erreurs, etapes, rang]);
  const soumettre = dernier ? etat.soumettre : navigation.continuer;
  return (
    <form ref={formulaire} noValidate className="formulaire formulaire-etapes" onSubmit={soumettre}>
      <Avancement rang={rang} total={etapes.length} retour={navigation.retour} />
      <ResumeErreurs erreurs={visibles} generale={dernier ? etat.generale : null} />
      <MentionObligatoire />
      <ContexteErreurs.Provider value={erreurs}>
        {etapes.map((etape, numero) => (
          <SectionEtape key={etape.titre} etape={etape} visible={numero === rang} />
        ))}
      </ContexteErreurs.Provider>
      <Pied etape={etapes[rang]} enCours={etat.enCours} libelle={dernier ? envoi : t.continuer} />
    </form>
  );
}

function useNavigationEtapes(
  etapes: EtapeFormulaire[],
  erreursEnvoi: Erreurs,
  formulaire: RefObject<HTMLFormElement | null>,
) {
  const [rang, setRang] = useState(0);
  const [erreursEtape, setErreursEtape] = useState<Erreurs>({});
  useRetourSurErreur(etapes, erreursEnvoi, rang, setRang);
  useTitreEtapeAuFocus(rang, formulaire);
  const continuer = verifierPuis(etapes[rang], setErreursEtape, () => setRang(rang + 1));
  const erreurs = useMemo(
    () => ({ ...erreursEnvoi, ...erreursEtape }),
    [erreursEnvoi, erreursEtape],
  );
  const retour = rang > 0 ? () => setRang(rang - 1) : undefined;
  return { rang, dernier: rang === etapes.length - 1, erreurs, continuer, retour };
}

/** « Continuer » vérifie les champs de l'étape, puis passe à la suivante s'ils sont bons. */
const verifierPuis =
  (
    etape: EtapeFormulaire | undefined,
    signaler: (erreurs: Erreurs) => void,
    suivante: () => void,
  ) =>
  (evenement: FormEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const lu = etape?.schema.safeParse(lireChamps(evenement.currentTarget));
    signaler(lu?.success ? {} : erreursParChamp(lu?.error as z.ZodError));
    if (lu?.success) suivante();
  };

/** Une erreur du serveur sur un champ d'une étape passée y ramène, pour qu'on la voie. */
function useRetourSurErreur(
  etapes: EtapeFormulaire[],
  erreursEnvoi: Erreurs,
  rang: number,
  setRang: (rang: number) => void,
) {
  const [envoiVu, setEnvoiVu] = useState(erreursEnvoi);
  if (envoiVu === erreursEnvoi) return;
  setEnvoiVu(erreursEnvoi);
  const enErreur = etapes.findIndex((etape) => Object.keys(filtrer(erreursEnvoi, etape)).length);
  if (enErreur >= 0 && enErreur < rang) setRang(enErreur);
}

/** Changer d'étape place la lecture sur son titre ; le premier affichage laisse le h1 de la page. */
function useTitreEtapeAuFocus(rang: number, formulaire: RefObject<HTMLFormElement | null>) {
  const premier = useRef(true);
  useEffect(() => {
    if (!premier.current)
      formulaire.current?.querySelector<HTMLElement>('.etape-visible h2')?.focus();
    premier.current = false;
  }, [rang, formulaire]);
}

const filtrer = (erreurs: Erreurs, etape?: EtapeFormulaire): Erreurs =>
  Object.fromEntries(
    Object.entries(erreurs).filter(([champ]) => champ in (etape?.schema.shape ?? {})),
  );

function Avancement({ rang, total, retour }: { rang: number; total: number; retour?: () => void }) {
  return (
    <div className="avancement-etapes">
      {retour ? (
        <button type="button" className="lien-retour" onClick={retour}>
          <Icone nom="retour" />
          {t.retourEtape}
        </button>
      ) : (
        <span />
      )}
      <span>{t.etapeSur(rang + 1, total)}</span>
      <span className="barre-etapes" aria-hidden="true">
        {Array.from({ length: total }, (_, numero) => (
          <span key={numero} className={numero <= rang ? 'faite' : undefined} />
        ))}
      </span>
    </div>
  );
}

const SectionEtape = ({ etape, visible }: { etape: EtapeFormulaire; visible: boolean }) => (
  <section hidden={!visible} className={visible ? 'etape-visible' : undefined}>
    <h2 tabIndex={-1}>{etape.titre}</h2>
    {etape.contenu}
  </section>
);

function Pied({
  etape,
  enCours,
  libelle,
}: {
  etape?: EtapeFormulaire;
  enCours: boolean;
  libelle: string;
}) {
  return (
    <>
      <Bouton type="submit" enCours={enCours}>
        {enCours ? t.enCours : libelle}
      </Bouton>
      {etape?.suite && <p className="suite-etape">{etape.suite}</p>}
    </>
  );
}
