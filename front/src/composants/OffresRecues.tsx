import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { accepterOffre, lireOffresRecues } from '../api/demandes';
import type { OffreRecue } from '../api/schemas';
import { formaterDateCourte, formaterDuree, formaterPrix, formaterPrixCourt } from '../format';
import { textes } from '../textes';
import { ActionConfirmee } from './Action';
import { Avatar } from './Avatar';
import { useAnnoncer } from './annonce';
import { Icone } from './Icone';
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
    <section>
      <h2>{t.titre}</h2>
      <Liste
        requete={requete}
        vide={t.vide}
        siVide={<LienVers chemin="/demandes" texte={t.voirDemandes} />}
        grille
      >
        {(offre) => <Offre offre={offre} demandeId={demandeId} />}
      </Liste>
    </section>
  );
}

/** Carte d'une offre : le prix en grand, l'artisan, le délai, un seul bouton. */
function Offre({ offre, demandeId }: { offre: OffreRecue; demandeId: number }) {
  const enAttente = offre.statut === 'EN_ATTENTE';
  return (
    <article className="offre">
      <Artisan offre={offre} />
      {!enAttente && <Statut valeur={offre.statut} />}
      <p className="offre-prix">{formaterPrixCourt(offre.prixProposeCentimes)}</p>
      <Conditions offre={offre} />
      {offre.description && <p className="offre-message texte-libre">{offre.description}</p>}
      {enAttente && <Acceptation offre={offre} demandeId={demandeId} />}
    </article>
  );
}

function Artisan({ offre: { artisan } }: { offre: OffreRecue }) {
  const nom = artisan?.nomAffichage ?? t.artisan;
  return (
    <div className="offre-artisan">
      <Avatar nom={nom} />
      <div>
        <h3>{nom}</h3>
        {artisan && (
          <>
            <span className="badge-verifie">
              <Icone nom="verifie" />
              {t.verifie}
            </span>
            <Note moyenne={artisan.noteMoyenne} nombre={artisan.nombreAvis} />
          </>
        )}
      </div>
    </div>
  );
}

function Conditions({ offre }: { offre: OffreRecue }) {
  const tarif = offre.artisan?.tarifHoraireIndicatifCentimes;
  const lignes: [Parameters<typeof Icone>[0]['nom'], string][] = [
    ['horloge', t.duree(formaterDuree(offre.dureeEstimeeHeures))],
    ['calendrier', t.valableJusquau(formaterDateCourte(offre.dateExpiration))],
  ];
  if (tarif) lignes.push(['offres', t.tarif(formaterPrixCourt(tarif))]);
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

function Acceptation({ offre, demandeId }: { offre: OffreRecue; demandeId: number }) {
  const naviguer = useNavigate();
  const annoncer = useAnnoncer();
  const artisan = offre.artisan?.nomAffichage ?? t.artisan;
  const accepter = async () => {
    const { missionId } = await accepterOffre(demandeId, offre.id);
    annoncer(t.acceptee, { chemin: `/missions/${missionId}` });
    await naviguer(`/missions/${missionId}`);
  };
  return (
    <ActionConfirmee
      large
      libelle={t.accepter}
      nomComplet={t.accepterOffre(artisan)}
      titre={t.confirmationTitre}
      texte={t.confirmation(artisan, formaterPrix(offre.prixProposeCentimes))}
      action={accepter}
    />
  );
}
