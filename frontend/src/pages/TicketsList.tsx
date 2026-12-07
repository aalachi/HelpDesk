import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api, formatDate, messageErreur } from '../api';
import { Alert } from '../components/Alert';
import { PrioriteBadge, StatutBadge } from '../components/Badges';
import { CATEGORIES, libelle, PRIORITES, STATUTS, type Page, type Technicien, type Ticket } from '../types';

const FILTRES = ['q', 'statut', 'priorite', 'categorie', 'technicienId'] as const;

export default function TicketsList() {
  const [params, setParams] = useSearchParams();
  const [page, setPage] = useState<Page<Ticket> | null>(null);
  const [techniciens, setTechniciens] = useState<Technicien[]>([]);
  const [erreur, setErreur] = useState<string | null>(null);
  const [recherche, setRecherche] = useState(params.get('q') ?? '');

  const numPage = Number(params.get('page') ?? 0);

  useEffect(() => {
    api.techniciens().then(setTechniciens).catch(() => undefined);
  }, []);

  useEffect(() => {
    const q = Object.fromEntries(FILTRES.map((k) => [k, params.get(k) ?? undefined]));
    api
      .tickets({ ...q, nonAssigne: params.get('nonAssigne') === 'true', page: numPage, size: 10 })
      .then((p) => {
        setPage(p);
        setErreur(null);
      })
      .catch((e) => setErreur(messageErreur(e)));
  }, [params, numPage]);

  const maj = (cle: string, valeur: string) => {
    const next = new URLSearchParams(params);
    if (valeur) next.set(cle, valeur);
    else next.delete(cle);
    next.delete('page');
    setParams(next);
  };

  const allerPage = (n: number) => {
    const next = new URLSearchParams(params);
    if (n > 0) next.set('page', String(n));
    else next.delete('page');
    setParams(next);
  };

  const filtresActifs = [...FILTRES, 'nonAssigne'].some((k) => params.get(k));

  return (
    <>
      <header className="page-head">
        <div>
          <h1>Tickets</h1>
          <p className="muted">{page ? `${page.totalElements} ticket(s)` : 'Chargement…'}</p>
        </div>
        <Link className="btn btn-primary" to="/tickets/nouveau">Nouveau ticket</Link>
      </header>

      <form
        className="filters"
        onSubmit={(e) => {
          e.preventDefault();
          maj('q', recherche.trim());
        }}
      >
        <input
          type="search"
          placeholder="Rechercher titre, description, demandeur…"
          value={recherche}
          onChange={(e) => setRecherche(e.target.value)}
          onBlur={() => maj('q', recherche.trim())}
        />
        <select value={params.get('statut') ?? ''} onChange={(e) => maj('statut', e.target.value)} aria-label="Statut">
          <option value="">Tous statuts</option>
          {STATUTS.map((s) => <option key={s} value={s}>{libelle(s)}</option>)}
        </select>
        <select value={params.get('priorite') ?? ''} onChange={(e) => maj('priorite', e.target.value)} aria-label="Priorité">
          <option value="">Toutes priorités</option>
          {PRIORITES.map((p) => <option key={p} value={p}>{libelle(p)}</option>)}
        </select>
        <select value={params.get('categorie') ?? ''} onChange={(e) => maj('categorie', e.target.value)} aria-label="Catégorie">
          <option value="">Toutes catégories</option>
          {CATEGORIES.map((c) => <option key={c} value={c}>{libelle(c)}</option>)}
        </select>
        <select value={params.get('technicienId') ?? ''} onChange={(e) => maj('technicienId', e.target.value)} aria-label="Technicien">
          <option value="">Tous techniciens</option>
          {techniciens.map((t) => <option key={t.id} value={t.id}>{t.prenom} {t.nom}</option>)}
        </select>
        <label className="check">
          <input
            type="checkbox"
            checked={params.get('nonAssigne') === 'true'}
            onChange={(e) => maj('nonAssigne', e.target.checked ? 'true' : '')}
          />
          Non assignés
        </label>
        {filtresActifs && (
          <button
            type="button"
            className="btn btn-ghost"
            onClick={() => {
              setRecherche('');
              setParams({});
            }}
          >
            Réinitialiser
          </button>
        )}
      </form>

      <Alert message={erreur} />

      <div className="card card-flush">
        <table className="table">
          <thead>
            <tr>
              <th>#</th>
              <th>Titre</th>
              <th>Priorité</th>
              <th>Statut</th>
              <th>Catégorie</th>
              <th>Technicien</th>
              <th>Créé le</th>
            </tr>
          </thead>
          <tbody>
            {page?.content.map((t) => (
              <tr key={t.id}>
                <td className="mono muted">{t.id}</td>
                <td>
                  <Link to={`/tickets/${t.id}`}>{t.titre}</Link>
                  <div className="sub">{t.demandeur}</div>
                </td>
                <td><PrioriteBadge priorite={t.priorite} /></td>
                <td><StatutBadge statut={t.statut} /></td>
                <td>{libelle(t.categorie)}</td>
                <td>{t.technicien?.nomComplet ?? <span className="muted">—</span>}</td>
                <td className="muted nowrap">{formatDate(t.dateCreation)}</td>
              </tr>
            ))}
            {page && page.content.length === 0 && (
              <tr><td colSpan={7} className="empty">Aucun ticket ne correspond à ces critères.</td></tr>
            )}
          </tbody>
        </table>
      </div>

      {page && page.totalPages > 1 && (
        <nav className="pager">
          <button className="btn" disabled={numPage === 0} onClick={() => allerPage(numPage - 1)}>← Précédent</button>
          <span className="muted">Page {numPage + 1} / {page.totalPages}</span>
          <button className="btn" disabled={numPage + 1 >= page.totalPages} onClick={() => allerPage(numPage + 1)}>Suivant →</button>
        </nav>
      )}
    </>
  );
}
