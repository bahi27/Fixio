import { useLocation } from 'react-router-dom';

/**
 * Jeton des liens envoyés par e-mail, placé après « # » : le navigateur ne l'envoie jamais au
 * serveur avec l'adresse de la page, ni aux autres sites dans l'en-tête Referer.
 */
export function useJetonDuLien(): string | null {
  const parametres = new URLSearchParams(useLocation().hash.replace(/^#/, ''));
  const jeton = parametres.get('jeton');
  return jeton && /^[A-Za-z0-9_-]{16,200}$/.test(jeton) ? jeton : null;
}
