import type { ReactNode } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { lireDemandes } from '../api/demandes';
import { CarteDemandeArtisan, CarteDemandeClient } from '../composants/CartesDemandes';
import { EtatVide } from '../composants/Liste';
import { LienVers } from '../composants/SuiteListeVide';
import { Icone } from '../composants/Icone';
import { textes } from '../textes';
import { ProfilAVerifier, estRefus, useDemandesDisponibles } from './DemandesDisponibles';

const { accueil } = textes;
const NOMBRE_CARTES = 4;

export function DernieresClient() {
  const requete = useQuery({ queryKey: ['demandes', {}, 0], queryFn: () => lireDemandes({}, 0) });
  const demandes = requete.data?.elements.slice(0, NOMBRE_CARTES) ?? [];
  if (demandes.length === 0) return null;
  return (
    <Dernieres titre={accueil.dernieresClient} lien="/demandes">
      {demandes.map((demande) => (
        <li key={demande.id}>
          <CarteDemandeClient demande={demande} niveau={3} />
        </li>
      ))}
    </Dernieres>
  );
}

export function DernieresArtisan() {
  const requete = useDemandesDisponibles();
  if (estRefus(requete.error)) return <ProfilAVerifier />;
  if (!requete.data) return null;
  const demandes = requete.data.elements.slice(0, NOMBRE_CARTES);
  if (demandes.length === 0) return <AucuneDemande />;
  return (
    <Dernieres titre={accueil.dernieresArtisan} lien="/artisan/demandes">
      {demandes.map((demande) => (
        <li key={demande.id}>
          <CarteDemandeArtisan demande={demande} niveau={3} />
        </li>
      ))}
    </Dernieres>
  );
}

function AucuneDemande() {
  return (
    <EtatVide texte={textes.artisan.demandesVide}>
      <LienVers chemin="/artisan/profil" texte={textes.artisan.ajouterMetiers} />
    </EtatVide>
  );
}

function Dernieres({
  titre,
  lien,
  children,
}: {
  titre: string;
  lien: string;
  children: ReactNode;
}) {
  return (
    <section aria-labelledby="titre-dernieres">
      <div className="ligne-titre">
        <h2 id="titre-dernieres">{titre}</h2>
        <ToutVoir lien={lien} />
      </div>
      <ul className="grille">{children}</ul>
    </section>
  );
}

function ToutVoir({ lien }: { lien: string }) {
  return (
    <Link to={lien} className="avec-icone">
      {accueil.toutVoir}
      <Icone nom="fleche" />
    </Link>
  );
}
