import type { ButtonHTMLAttributes } from 'react';

interface Proprietes extends ButtonHTMLAttributes<HTMLButtonElement> {
  apparence?: 'principal' | 'secondaire' | 'danger';
  /** Le bouton reste atteignable au clavier pendant l'envoi, mais ne répond plus. */
  enCours?: boolean;
}

export function Bouton({
  apparence = 'principal',
  enCours = false,
  type = 'button',
  onClick,
  ...autres
}: Proprietes) {
  return (
    <button
      {...autres}
      type={type}
      className={`bouton bouton-${apparence}`}
      aria-disabled={enCours}
      onClick={enCours ? (evenement) => evenement.preventDefault() : onClick}
    />
  );
}
