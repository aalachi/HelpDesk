import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api, formatDate, messageErreur } from '../api';
import { Alert } from '../components/Alert';
import { PrioriteBadge, StatutBadge } from '../components/Badges';
import { libelle, type Commentaire, type Historique, type Statut, type Technicien, type Ticket } from '../types';

const ACTION_STATUT: Record<Statut, string> = {
  OUVERT: 'Rouvrir',
  EN_COURS: 'Prendre en charge',
  EN_ATTENTE: 'Mettre en attente',
  RESOLU: 'Résoudre',
  FERME: 'Fermer',
};

export default function TicketDetail() {
  const id = Number(useParams().id);
  const navigate = useNavigate();
  const [ticket, setTicket] = useState<Ticket | null>(null);
  const [commentaires, setCommentaires] = useState<Commentaire[]>([]);
  const [historique, setHistorique] = useState<Historique[]>([]);
  const [eligibles, setEligibles] = useState<Technicien[]>([]);
  const [erreur, setErreur] = useState<string | null>(null);

  const [cible, setCible] = useState<Statut | null>(null);
  const [noteStatut, setNoteStatut] = useState('');
  const [technicienChoisi, setTechnicienChoisi] = useState('');
  const [auteur, setAuteur] = useState('');
  const [contenu, setContenu] = useState('');

  const charger = useCallback(async () => {
    try {
      const t = await api.ticket(id);
      setTicket(t);
      const [c, h] = await Promise.all([api.commentaires(id), api.historique(id)]);
      setCommentaires(c);
      setHistorique(h);
      setEligibles(t.statut === 'RESOLU' || t.statut === 'FERME' ? [] : await api.eligibles(id));
    } catch (e) {
      setErreur(messageErreur(e));
    }
  }, [id]);

  useEffect(() => {
    charger();
  }, [charger]);

  const agir = async (action: () => Promise<unknown>) => {
    setErreur(null);
    try {
      await action();
      await charger();
      return true;
    } catch (e) {
      setErreur(messageErreur(e));
      return false;
    }
  };

  const validerStatut = async (e: FormEvent) => {
    e.preventDefault();
    if (!cible) return;
    const ok = await agir(() => api.changerStatut(id, { statut: cible, commentaire: noteStatut || undefined }));
    if (ok) {
      setCible(null);
      setNoteStatut('');
    }
  };

  const assigner = async (e: FormEvent) => {
    e.preventDefault();
    if (!technicienChoisi) return;
    if (await agir(() => api.assigner(id, Number(technicienChoisi)))) setTechnicienChoisi('');
  };

  const commenter = async (e: FormEvent) => {
    e.preventDefault();
    if (await agir(() => api.commenter(id, { auteur, contenu }))) setContenu('');
  };

  const supprimer = async () => {
    if (!window.confirm(`Supprimer définitivement le ticket #${id} ?`)) return;
    try {
      await api.supprimerTicket(id);
      navigate('/tickets');
    } catch (e) {
      setErreur(messageErreur(e));
    }
  };

  if (!ticket) {
    return (
      <>
        <Link className="back" to="/tickets">← Tickets</Link>
        <Alert message={erreur} />
        {!erreur && <p className="muted">Chargement…</p>}
      </>
    );
  }

  const ferme = ticket.statut === 'FERME';
  const termine = ferme || ticket.statut === 'RESOLU';

  return (
    <>
      <header className="page-head">
        <div>
          <Link className="back" to="/tickets">← Tickets</Link>
          <h1>
            <span className="mono muted">#{ticket.id}</span> {ticket.titre}
          </h1>
          <div className="meta">
            <StatutBadge statut={ticket.statut} />
            <PrioriteBadge priorite={ticket.priorite} />
            <span className="muted">{libelle(ticket.categorie)}</span>
            <span className="muted">· ouvert par {ticket.demandeur}</span>
          </div>
        </div>
        <div className="head-actions">
          {!ferme && <Link className="btn" to={`/tickets/${id}/modifier`}>Modifier</Link>}
          <button className="btn btn-danger-ghost" onClick={supprimer}>Supprimer</button>
        </div>
      </header>

      <Alert message={erreur} onClose={() => setErreur(null)} />

      <div className="detail">
        <div className="detail-main">
          <section className="card">
            <h2>Description</h2>
            <p className="prewrap">{ticket.description}</p>
          </section>

          <section className="card">
            <h2>Commentaires <span className="count">{commentaires.length}</span></h2>
            {commentaires.length === 0 && <p className="muted">Aucun commentaire pour le moment.</p>}
            <ul className="comments">
              {commentaires.map((c) => (
                <li key={c.id}>
                  <div className="comment-head">
                    <strong>{c.auteur}</strong>
                    <span className="muted">{formatDate(c.dateCreation)}</span>
                  </div>
                  <p className="prewrap">{c.contenu}</p>
                </li>
              ))}
            </ul>
            {!ferme && (
              <form className="comment-form" onSubmit={commenter}>
                <input placeholder="Votre nom" value={auteur} onChange={(e) => setAuteur(e.target.value)} required maxLength={100} />
                <textarea placeholder="Ajouter un commentaire…" rows={3} value={contenu} onChange={(e) => setContenu(e.target.value)} required maxLength={1000} />
                <button className="btn btn-primary" disabled={!auteur.trim() || !contenu.trim()}>Commenter</button>
              </form>
            )}
          </section>
        </div>

        <aside className="detail-side">
          <section className="card">
            <h2>Statut</h2>
            {ticket.transitionsPossibles.length === 0 ? (
              <p className="muted">Ticket fermé : aucune action possible.</p>
            ) : (
              <div className="stack">
                {ticket.transitionsPossibles.map((s) => (
                  <button
                    key={s}
                    className={`btn ${cible === s ? 'btn-primary' : ''}`}
                    onClick={() => setCible(cible === s ? null : s)}
                  >
                    {ACTION_STATUT[s]}
                  </button>
                ))}
              </div>
            )}
            {cible && (
              <form className="stack inline-form" onSubmit={validerStatut}>
                <textarea
                  rows={3}
                  placeholder={cible === 'RESOLU' ? 'Décrivez la résolution (obligatoire)' : 'Commentaire (facultatif)'}
                  value={noteStatut}
                  onChange={(e) => setNoteStatut(e.target.value)}
                  maxLength={1000}
                />
                <button className="btn btn-primary" disabled={cible === 'RESOLU' && !noteStatut.trim()}>
                  Confirmer : {libelle(cible)}
                </button>
              </form>
            )}
          </section>

          <section className="card">
            <h2>Technicien</h2>
            <p>
              {ticket.technicien ? (
                <>
                  <strong>{ticket.technicien.nomComplet}</strong>
                  <span className="muted"> · {libelle(ticket.technicien.specialite)}</span>
                </>
              ) : (
                <span className="warn">Non assigné</span>
              )}
            </p>
            {!termine && (
              <form className="stack" onSubmit={assigner}>
                <select value={technicienChoisi} onChange={(e) => setTechnicienChoisi(e.target.value)} aria-label="Technicien">
                  <option value="">
                    {eligibles.length ? (ticket.technicien ? 'Réassigner à…' : 'Assigner à…') : 'Aucun technicien éligible'}
                  </option>
                  {eligibles.map((t) => (
                    <option key={t.id} value={t.id}>
                      {t.prenom} {t.nom} ({t.ticketsActifs} actif{t.ticketsActifs > 1 ? 's' : ''})
                    </option>
                  ))}
                </select>
                <button className="btn" disabled={!technicienChoisi}>Assigner</button>
                <span className="field-help">
                  Techniciens disponibles en {libelle(ticket.categorie)}, du moins chargé au plus chargé.
                </span>
              </form>
            )}
          </section>

          <section className="card">
            <h2>Dates</h2>
            <dl className="dates">
              <dt>Création</dt><dd>{formatDate(ticket.dateCreation)}</dd>
              <dt>Mise à jour</dt><dd>{formatDate(ticket.dateMiseAJour)}</dd>
              <dt>Résolution</dt><dd>{formatDate(ticket.dateResolution)}</dd>
            </dl>
          </section>

          <section className="card">
            <h2>Historique</h2>
            <ol className="timeline">
              {[...historique].reverse().map((h) => (
                <li key={h.id}>
                  <span className="tl-action">{libelle(h.action)}</span>
                  <span className="tl-detail">{decrire(h)}</span>
                  <span className="tl-date muted">{formatDate(h.date)}</span>
                </li>
              ))}
            </ol>
          </section>
        </aside>
      </div>
    </>
  );
}

function decrire(h: Historique): string {
  switch (h.action) {
    case 'CHANGEMENT_STATUT':
    case 'CHANGEMENT_PRIORITE':
    case 'CHANGEMENT_CATEGORIE':
      return `${libelle(h.ancienneValeur)} → ${libelle(h.nouvelleValeur)}`;
    case 'ASSIGNATION':
      return h.ancienneValeur ? `${h.ancienneValeur} → ${h.nouvelleValeur}` : `à ${h.nouvelleValeur}`;
    case 'COMMENTAIRE':
      return `par ${h.nouvelleValeur}`;
    case 'CREATION':
      return 'Ticket ouvert';
    default:
      return h.nouvelleValeur ?? '';
  }
}
