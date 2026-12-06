import type { ButtonHTMLAttributes } from 'react';

export type Apparence = 'principal' | 'secondaire' | 'danger' | 'discret';

interface Proprietes extends ButtonHTMLAttributes<HTMLButtonElement> {
  apparence?: Apparence;
  /** Le bouton reste atteignable au clavier pendant l'envoi, mais ne répond plus. */
  enCours?: boolean;
  /** Toute la largeur disponible. */
  large?: boolean;
}

export function Bouton({
  apparence = 'principal',
  enCours = false,
  large = false,
  type = 'button',
  onClick,
  ...autres
}: Proprietes) {
  return (
    <button
      {...autres}
      type={type}
      className={`bouton bouton-${apparence}${large ? ' bouton-large' : ''}`}
      aria-disabled={enCours}
      onClick={enCours ? (evenement) => evenement.preventDefault() : onClick}
    />
  );
}
