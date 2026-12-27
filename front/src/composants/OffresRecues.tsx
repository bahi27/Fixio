import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { lireOffresRecues } from '../api/demandes';
import type { OffreRecue } from '../api/schemas';
import { formaterDuree, formaterPrixCourt } from '../format';
import { textes } from '../textes';
import { Avatar } from './Avatar';
import { ChoisirOffre, nomArtisan } from './ChoisirOffre';
import { distinctions } from './distinctions';
import type { Distinction } from './distinctions';
import { Donnees } from './Donnees';
import { Icone } from './Icone';
import { EtatVide } from './Liste';
import { Note } from './Note';
import { listeMoyens } from './PaiementDirect';
import { Statut } from './Statut';

const { offresRecues: t } = textes;

/** Les offres d'abord : qui a répondu, à quel prix, et un bouton pour choisir. */
export function OffresRecues({ demandeId }: { demandeId: number }) {
  const requete = useQuery({
    queryKey: ['offres-recues', demandeId, 0],
    queryFn: () => lireOffresRecues(demandeId, 0),
  });
  return (
    <Donnees requete={requete}>
      {({ elements }) =>
        elements.length === 0 ? (
          <EtatVide texte={t.vide} />
        ) : (
          <ListeOffres offres={elements} demandeId={demandeId} />
        )
      }
    </Donnees>
  );
}

function ListeOffres({ offres, demandeId }: { offres: OffreRecue[]; demandeId: number }) {
  const badges = distinctions(offres);
  const premiere = offres.find((offre) => offre.statut === 'EN_ATTENTE');
  return (
    <ul className="offres-choix">
      {offres.map((offre) => (
        <li key={offre.id}>
          <CarteOffre
            offre={offre}
            demandeId={demandeId}
            badges={badges.get(offre.id) ?? []}
            principale={offre === premiere}
          />
        </li>
      ))}
    </ul>
  );
}

interface Carte {
  offre: OffreRecue;
  demandeId: number;
  badges: Distinction[];
  /** Un seul bouton principal par écran : celui de la première offre en attente. */
  principale: boolean;
}

function CarteOffre({ offre, demandeId, badges, principale }: Carte) {
  const nom = nomArtisan(offre);
  return (
    <article className="offre-choix">
      <Avatar nom={nom} photo={offre.artisan?.photo} taille="grand" />
      <div className="offre-choix-corps">
        <h3>
          <Link to={`/demandes/${demandeId}/offres/${offre.id}`}>{nom}</Link>
          <Badges badges={badges} />
        </h3>
        <Details offre={offre} />
      </div>
      <div className="offre-choix-prix">
        <strong>{formaterPrixCourt(offre.prixProposeCentimes)}</strong>
        <Choix offre={offre} demandeId={demandeId} principale={principale} />
      </div>
    </article>
  );
}

const Badges = ({ badges }: { badges: Distinction[] }) =>
  badges.map((badge) => (
    <span key={badge} className="pastille-texte">
      {t[badge]}
    </span>
  ));

const ConfianceCourte = ({ artisan }: { artisan: NonNullable<OffreRecue['artisan']> }) => (
  <p className="offre-confiance">
    <Note moyenne={artisan.noteMoyenne} nombre={artisan.nombreAvis} />
    <span className="avec-icone">
      <Icone nom="verifie" />
      {t.verifieCourt}
    </span>
  </p>
);

function Details({ offre }: { offre: OffreRecue }) {
  const { artisan, description, dureeEstimeeHeures } = offre;
  const duree = t.environ(formaterDuree(dureeEstimeeHeures));
  return (
    <>
      {artisan && <ConfianceCourte artisan={artisan} />}
      {description && <p className="offre-citation">« {description} »</p>}
      <p className="offre-conditions">
        {artisan ? `${duree} · ${t.paiement(listeMoyens(artisan.moyensPaiement))}` : duree}
      </p>
    </>
  );
}

function Choix({ offre, demandeId, principale }: Omit<Carte, 'badges'>) {
  if (offre.statut !== 'EN_ATTENTE') return <Statut valeur={offre.statut} />;
  return (
    <ChoisirOffre
      offre={offre}
      demandeId={demandeId}
      apparence={principale ? 'principal' : 'secondaire'}
    />
  );
}
