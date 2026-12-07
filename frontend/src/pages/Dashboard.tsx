import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, formatDate, messageErreur } from '../api';
import { Alert } from '../components/Alert';
import { PrioriteBadge, StatutBadge } from '../components/Badges';
import { libelle, PRIORITES, STATUTS, type Statistiques, type Ticket } from '../types';

export default function Dashboard() {
  const [stats, setStats] = useState<Statistiques | null>(null);
  const [urgents, setUrgents] = useState<Ticket[]>([]);
  const [erreur, setErreur] = useState<string | null>(null);

  useEffect(() => {
    Promise.all([
      api.statistiques(),
      api.tickets({ priorite: 'CRITIQUE', size: 50 }),
    ])
      .then(([s, critiques]) => {
        setStats(s);
        setUrgents(critiques.content.filter((t) => t.statut !== 'RESOLU' && t.statut !== 'FERME'));
      })
      .catch((e) => setErreur(messageErreur(e)));
  }, []);

  const actifs = stats ? stats.parStatut.OUVERT + stats.parStatut.EN_COURS + stats.parStatut.EN_ATTENTE : 0;

  return (
    <>
      <header className="page-head">
        <div>
          <h1>Tableau de bord</h1>
          <p className="muted">Vue d'ensemble des incidents en cours</p>
        </div>
        <Link className="btn btn-primary" to="/tickets/nouveau">Nouveau ticket</Link>
      </header>
      <Alert message={erreur} />

      {stats && (
        <>
          <section className="kpis">
            <div className="kpi"><span className="kpi-label">Tickets actifs</span><span className="kpi-value">{actifs}</span></div>
            <div className="kpi"><span className="kpi-label">Non assignés</span><span className="kpi-value">{stats.actifsNonAssignes}</span></div>
            <div className="kpi"><span className="kpi-label">Critiques</span><span className="kpi-value kpi-alert">{stats.parPriorite.CRITIQUE}</span></div>
            <div className="kpi"><span className="kpi-label">Techniciens disponibles</span><span className="kpi-value">{stats.techniciensDisponibles}</span></div>
          </section>

          <section className="grid-2">
            <div className="card">
              <h2>Par statut</h2>
              <Barres valeurs={STATUTS.map((s) => [libelle(s), stats.parStatut[s], `statut-${s.toLowerCase()}`])} total={stats.total} />
            </div>
            <div className="card">
              <h2>Par priorité</h2>
              <Barres valeurs={PRIORITES.map((p) => [libelle(p), stats.parPriorite[p], `prio-bar-${p.toLowerCase()}`])} total={stats.total} />
            </div>
          </section>
        </>
      )}

      <section className="card">
        <h2>Incidents critiques non résolus</h2>
        {urgents.length === 0 ? (
          <p className="muted">Aucun incident critique en attente.</p>
        ) : (
          <table className="table">
            <tbody>
              {urgents.map((t) => (
                <tr key={t.id}>
                  <td className="mono muted">#{t.id}</td>
                  <td><Link to={`/tickets/${t.id}`}>{t.titre}</Link></td>
                  <td><PrioriteBadge priorite={t.priorite} /></td>
                  <td><StatutBadge statut={t.statut} /></td>
                  <td>{t.technicien?.nomComplet ?? <span className="warn">Non assigné</span>}</td>
                  <td className="muted">{formatDate(t.dateCreation)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </>
  );
}

function Barres({ valeurs, total }: { valeurs: [string, number, string][]; total: number }) {
  return (
    <ul className="bars">
      {valeurs.map(([label, n, cls]) => (
        <li key={label}>
          <span className="bar-label">{label}</span>
          <span className="bar-track">
            <span className={`bar-fill ${cls}`} style={{ width: total ? `${(n / total) * 100}%` : 0 }} />
          </span>
          <span className="bar-value">{n}</span>
        </li>
      ))}
    </ul>
  );
}
