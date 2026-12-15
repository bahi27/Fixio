import { Link } from 'react-router-dom';
import { lireDemandes } from '../api/demandes';
import { CarteDemandeClient } from '../composants/CartesDemandes';
import { Icone } from '../composants/Icone';
import { Liste } from '../composants/Liste';
import { Page } from '../composants/Page';
import { textes } from '../textes';
import { useListePaginee } from '../composants/listePaginee';

const { demandes } = textes;

export function MesDemandes() {
  const requete = useListePaginee(['demandes'], lireDemandes);
  return (
    <Page titre={demandes.titre}>
      <Liste requete={requete} vide={demandes.vide} siVide={<LienDeposer />} grille>
        {(demande) => <CarteDemandeClient demande={demande} />}
      </Liste>
    </Page>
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
