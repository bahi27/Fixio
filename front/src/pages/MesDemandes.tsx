import { Link } from 'react-router-dom';
import { lireDemandes } from '../api/demandes';
import { CarteDemandeClient } from '../composants/CartesDemandes';
import { Icone } from '../composants/Icone';
import { ListeParStatut } from '../composants/ListeParStatut';
import { textes } from '../textes';

const STATUTS = ['BROUILLON', 'PUBLIEE', 'ATTRIBUEE', 'TERMINEE', 'ANNULEE'] as const;

export function MesDemandes() {
  return (
    <ListeParStatut
      cle="demandes"
      chemin="/demandes"
      lire={lireDemandes}
      choix={STATUTS}
      vide={textes.demandes.vide}
      siVide={<LienDeposer />}
    >
      {(demande) => <CarteDemandeClient demande={demande} />}
    </ListeParStatut>
  );
}

export function LienDeposer() {
  return (
    <Link to="/demandes/nouvelle" className="bouton bouton-principal">
      <Icone nom="plus" />
      {textes.navigation.deposer}
    </Link>
  );
}
