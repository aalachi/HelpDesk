import { libelle, type Priorite, type Statut } from '../types';

export function StatutBadge({ statut }: { statut: Statut }) {
  return <span className={`badge statut-${statut.toLowerCase()}`}>{libelle(statut)}</span>;
}

export function PrioriteBadge({ priorite }: { priorite: Priorite }) {
  return (
    <span className={`prio prio-${priorite.toLowerCase()}`}>
      <span className="prio-dot" aria-hidden />
      {libelle(priorite)}
    </span>
  );
}
