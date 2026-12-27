import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { lireOffresRecues } from '../api/demandes';
import type { OffreRecue } from '../api/schemas';
import { formaterDateCourte, formaterDuree, formaterPrixCourt } from '../format';
import { textes } from '../textes';
import { listeMoyens } from './PaiementDirect';
import { Avatar } from './Avatar';
import { Icone } from './Icone';
import type { NomIcone } from './Icone';
import { Liste } from './Liste';
import { Note } from './Note';
import { usePage } from './parametres';
import { Statut } from './Statut';
import { LienVers } from './SuiteListeVide';

const { offresRecues: t } = textes;

export function OffresRecues({ demandeId }: { demandeId: number }) {
  const page = usePage();
  const requete = useQuery({
    queryKey: ['offres-recues', demandeId, page],
    queryFn: () => lireOffresRecues(demandeId, page),
  });
  return (
    <Liste
      requete={requete}
      vide={t.vide}
      siVide={<LienVers chemin="/demandes" texte={t.voirDemandes} />}
      grille
    >
      {(offre) => <Offre offre={offre} lien={`/demandes/${demandeId}/offres/${offre.id}`} />}
    </Liste>
  );
}

/** Carte d'une offre : le prix en grand, l'artisan, le délai. On l'accepte sur sa page. */
function Offre({ offre, lien }: { offre: OffreRecue; lien: string }) {
  return (
    <article className="offre carte-resume">
      <Artisan offre={offre} lien={lien} />
      {offre.statut !== 'EN_ATTENTE' && <Statut valeur={offre.statut} />}
      <p className="offre-prix">{formaterPrixCourt(offre.prixProposeCentimes)}</p>
      <Conditions offre={offre} />
    </article>
  );
}

function Artisan({ offre: { artisan }, lien }: { offre: OffreRecue; lien: string }) {
  const nom = artisan?.nomAffichage ?? t.artisan;
  return (
    <div className="offre-artisan">
      <Avatar nom={nom} />
      <div>
        <h3 className="titre-lien">
          <Link to={lien}>{t.titreDetail(nom)}</Link>
        </h3>
        {artisan && <Confiance artisan={artisan} />}
      </div>
    </div>
  );
}

/** Ce qui aide à choisir : artisan vérifié, note moyenne. */
export function Confiance({ artisan }: { artisan: NonNullable<OffreRecue['artisan']> }) {
  return (
    <>
      <span className="badge-verifie">
        <Icone nom="verifie" />
        {t.verifie}
      </span>
      <Note moyenne={artisan.noteMoyenne} nombre={artisan.nombreAvis} />
    </>
  );
}

function Conditions({ offre }: { offre: OffreRecue }) {
  const lignes: [NomIcone, string][] = [
    ['horloge', t.duree(formaterDuree(offre.dureeEstimeeHeures))],
    ['calendrier', t.valableJusquau(formaterDateCourte(offre.dateExpiration))],
    ...(offre.artisan
      ? [['carte', listeMoyens(offre.artisan.moyensPaiement)] as [NomIcone, string]]
      : []),
  ];
  return (
    <ul className="offre-conditions">
      {lignes.map(([icone, texte]) => (
        <li key={texte} className="avec-icone">
          <Icone nom={icone} />
          {texte}
        </li>
      ))}
    </ul>
  );
}
