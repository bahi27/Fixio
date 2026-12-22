import { EDITEUR } from '../config/editeur';

export const LienContact = () => <a href={`mailto:${EDITEUR.contact}`}>{EDITEUR.contact}</a>;
