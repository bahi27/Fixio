import { useQuery } from '@tanstack/react-query';
import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { lireDemandes } from '../api/demandes';
import type { Role } from '../api/schemas';
import { useSession } from '../auth/session';
import { CarteDemandeArtisan, CarteDemandeClient } from '../composants/CartesDemandes';
import { Icone } from '../composants/Icone';
import { iconeCategorie, useMetiers } from '../composants/metiers';
import { Page } from '../composants/Page';
import { Recherche } from '../composants/Recherche';
import { textes } from '../textes';
import { ProfilAVerifier, estRefus, useDemandesDisponibles } from './DemandesDisponibles';

const { accueil } = textes;
const NOMBRE_CARTES = 4;

export function Accueil() {
  const role = useSession().data?.role;
  return (
    <Page titre={accueil.titre} classe="accueil">
      {role !== 'ARTISAN' && role !== 'ADMIN' && <Recherche grande />}
      {role !== 'ARTISAN' && role !== 'ADMIN' && <Categories />}
      <Suite role={role} />
    </Page>
  );
}

/** Ce qui suit la recherche dépend de la personne : ses demandes, ou nos garanties. */
function Suite({ role }: { role: Role | undefined }) {
  if (role === 'CLIENT') return <DernieresClient />;
  if (role === 'ARTISAN') return <DernieresArtisan />;
  if (role === 'ADMIN') {
    return (
      <Link to="/admin/artisans" className="bouton bouton-principal">
        {textes.navigation.verification}
      </Link>
    );
  }
  return <Garanties />;
}

/** Les catégories ne s'affichent qu'une fois lues : elles ne sont qu'un raccourci. */
function Categories() {
  const categories = useMetiers().data?.categories ?? [];
  if (categories.length === 0) return null;
  return (
    <section aria-labelledby="titre-metiers">
      <h2 id="titre-metiers">{accueil.metiers}</h2>
      <ul className="categories">
        {categories.map(({ id, nom }) => (
          <li key={id}>
            <Categorie nom={nom} />
          </li>
        ))}
      </ul>
    </section>
  );
}

function Categorie({ nom }: { nom: string }) {
  return (
    <Link to={`/recherche?q=${encodeURIComponent(nom)}`} className="categorie">
      <span className="pastille-icone">
        <Icone nom={iconeCategorie(nom)} />
      </span>
      {nom}
    </Link>
  );
}

function DernieresClient() {
  const requete = useQuery({ queryKey: ['demandes', 0], queryFn: () => lireDemandes(0) });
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

function DernieresArtisan() {
  const requete = useDemandesDisponibles(0);
  if (estRefus(requete.error)) return <ProfilAVerifier />;
  const demandes = requete.data?.elements.slice(0, NOMBRE_CARTES) ?? [];
  if (demandes.length === 0) return null;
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

function Garanties() {
  return (
    <>
      <section aria-labelledby="titre-garanties">
        <h2 id="titre-garanties">{accueil.garantiesTitre}</h2>
        <ul className="garanties">
          {accueil.garanties.map(([icone, texte]) => (
            <li key={texte}>
              <span className="pastille-icone">
                <Icone nom={icone} />
              </span>
              {texte}
            </li>
          ))}
        </ul>
      </section>
      <BandeauArtisan />
    </>
  );
}

function BandeauArtisan() {
  return (
    <section className="bandeau-artisan">
      <h2>{accueil.artisanTitre}</h2>
      <Link to="/inscription?role=artisan" className="bouton bouton-secondaire">
        {accueil.artisanLien}
      </Link>
    </section>
  );
}
