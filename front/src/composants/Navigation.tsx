import { NavLink } from 'react-router-dom';
import type { Role } from '../api/schemas';
import { textes } from '../textes';
import { Icone } from './Icone';
import type { NomIcone } from './Icone';

const { navigation } = textes;

type Lien = [chemin: string, libelle: string, icone: NomIcone];

const LIENS: Record<Role, Lien[]> = {
  CLIENT: [
    ['/demandes', navigation.mesDemandes, 'demandes'],
    ['/missions', navigation.mesMissions, 'missions'],
  ],
  ARTISAN: [
    ['/artisan/demandes', navigation.demandesDisponibles, 'demandes'],
    ['/artisan/offres', navigation.mesOffres, 'offres'],
    ['/artisan/missions', navigation.mesMissions, 'missions'],
    ['/artisan/paiements', navigation.paiements, 'carte'],
    ['/artisan/versements', navigation.versements, 'boite'],
    ['/artisan/profil', navigation.monProfil, 'profil'],
  ],
  ADMIN: [
    ['/admin/artisans', navigation.verification, 'verifie'],
    ['/admin/comptes', navigation.comptes, 'profil'],
    ['/admin/demandes', navigation.moderation, 'demandes'],
    ['/admin/offres', navigation.offres, 'offres'],
    ['/admin/missions', navigation.missions, 'missions'],
    ['/admin/paiements', navigation.paiements, 'carte'],
    ['/admin/versements', navigation.versements, 'fleche'],
    ['/admin/comptes-versement', navigation.comptesVersement, 'cadenas'],
    ['/admin/avis', navigation.avis, 'etoile'],
    ['/admin/messages', navigation.messagesSignales, 'drapeau'],
    ['/admin/journal', navigation.journal, 'boite'],
  ],
};

/** Écrans du rôle connecté. */
export function Navigation({ role }: { role: Role }) {
  return (
    <nav aria-label={navigation.principale}>
      <ul>
        {LIENS[role].map(([chemin, libelle, icone]) => (
          <li key={chemin}>
            <NavLink to={chemin} className="lien-menu">
              <Icone nom={icone} />
              {libelle}
            </NavLink>
          </li>
        ))}
      </ul>
    </nav>
  );
}
