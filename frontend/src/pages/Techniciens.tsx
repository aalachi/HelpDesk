import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { api, erreursChamps, messageErreur } from '../api';
import { Alert } from '../components/Alert';
import { CATEGORIES, libelle, type Categorie, type Technicien } from '../types';
import { Champ } from './TicketForm';

interface Champs {
  nom: string;
  prenom: string;
  email: string;
  telephone: string;
  specialite: Categorie;
  disponible: boolean;
}

const VIDE: Champs = { nom: '', prenom: '', email: '', telephone: '', specialite: 'RESEAU', disponible: true };

export default function Techniciens() {
  const [liste, setListe] = useState<Technicien[]>([]);
  const [specialite, setSpecialite] = useState('');
  const [disponible, setDisponible] = useState('');
  const [erreur, setErreur] = useState<string | null>(null);
  const [edition, setEdition] = useState<number | 'nouveau' | null>(null);
  const [champs, setChamps] = useState<Champs>(VIDE);
  const [erreurs, setErreurs] = useState<Record<string, string>>({});

  const charger = useCallback(() => {
    api
      .techniciens({ specialite, disponible })
      .then(setListe)
      .catch((e) => setErreur(messageErreur(e)));
  }, [specialite, disponible]);

  useEffect(charger, [charger]);

  const ouvrir = (t?: Technicien) => {
    setErreurs({});
    setErreur(null);
    if (t) {
      setEdition(t.id);
      setChamps({ nom: t.nom, prenom: t.prenom, email: t.email, telephone: t.telephone ?? '', specialite: t.specialite, disponible: t.disponible });
    } else {
      setEdition('nouveau');
      setChamps(VIDE);
    }
  };

  const enregistrer = async (e: FormEvent) => {
    e.preventDefault();
    setErreurs({});
    try {
      if (edition === 'nouveau') await api.creerTechnicien(champs);
      else if (edition !== null) await api.modifierTechnicien(edition, champs);
      setEdition(null);
      charger();
    } catch (err) {
      setErreurs(erreursChamps(err));
      setErreur(messageErreur(err));
    }
  };

  const action = async (fn: () => Promise<unknown>) => {
    setErreur(null);
    try {
      await fn();
      charger();
    } catch (e) {
      setErreur(messageErreur(e));
    }
  };

  const set = <K extends keyof Champs>(k: K, v: Champs[K]) => setChamps((c) => ({ ...c, [k]: v }));

  return (
    <>
      <header className="page-head">
        <div>
          <h1>Techniciens</h1>
          <p className="muted">{liste.length} technicien(s)</p>
        </div>
        <button className="btn btn-primary" onClick={() => ouvrir()}>Nouveau technicien</button>
      </header>

      <div className="filters">
        <select value={specialite} onChange={(e) => setSpecialite(e.target.value)} aria-label="Spécialité">
          <option value="">Toutes spécialités</option>
          {CATEGORIES.map((c) => <option key={c} value={c}>{libelle(c)}</option>)}
        </select>
        <select value={disponible} onChange={(e) => setDisponible(e.target.value)} aria-label="Disponibilité">
          <option value="">Toutes disponibilités</option>
          <option value="true">Disponibles</option>
          <option value="false">Indisponibles</option>
        </select>
      </div>

      <Alert message={erreur} onClose={() => setErreur(null)} />

      {edition !== null && (
        <form className="card form" onSubmit={enregistrer} noValidate>
          <h2>{edition === 'nouveau' ? 'Nouveau technicien' : 'Modifier le technicien'}</h2>
          <div className="row">
            <Champ label="Prénom" erreur={erreurs.prenom}>
              <input value={champs.prenom} onChange={(e) => set('prenom', e.target.value)} />
            </Champ>
            <Champ label="Nom" erreur={erreurs.nom}>
              <input value={champs.nom} onChange={(e) => set('nom', e.target.value)} />
            </Champ>
          </div>
          <div className="row">
            <Champ label="Email" erreur={erreurs.email}>
              <input type="email" value={champs.email} onChange={(e) => set('email', e.target.value)} />
            </Champ>
            <Champ label="Téléphone" erreur={erreurs.telephone}>
              <input value={champs.telephone} onChange={(e) => set('telephone', e.target.value)} />
            </Champ>
          </div>
          <div className="row">
            <Champ label="Spécialité" erreur={erreurs.specialite}>
              <select value={champs.specialite} onChange={(e) => set('specialite', e.target.value as Categorie)}>
                {CATEGORIES.map((c) => <option key={c} value={c}>{libelle(c)}</option>)}
              </select>
            </Champ>
            <label className="check check-field">
              <input type="checkbox" checked={champs.disponible} onChange={(e) => set('disponible', e.target.checked)} />
              Disponible
            </label>
          </div>
          <div className="actions">
            <button type="button" className="btn btn-ghost" onClick={() => setEdition(null)}>Annuler</button>
            <button className="btn btn-primary">Enregistrer</button>
          </div>
        </form>
      )}

      <div className="card card-flush">
        <table className="table">
          <thead>
            <tr>
              <th>Nom</th>
              <th>Spécialité</th>
              <th>Contact</th>
              <th>Tickets actifs</th>
              <th>Disponibilité</th>
              <th />
            </tr>
          </thead>
          <tbody>
            {liste.map((t) => (
              <tr key={t.id}>
                <td><strong>{t.prenom} {t.nom}</strong></td>
                <td>{libelle(t.specialite)}</td>
                <td>
                  {t.email}
                  {t.telephone && <div className="sub">{t.telephone}</div>}
                </td>
                <td>
                  {t.ticketsActifs > 0 ? <Link to={`/tickets?technicienId=${t.id}`}>{t.ticketsActifs}</Link> : <span className="muted">0</span>}
                </td>
                <td>
                  <button
                    className={`toggle ${t.disponible ? 'on' : ''}`}
                    onClick={() => action(() => api.disponibilite(t.id, !t.disponible))}
                    aria-pressed={t.disponible}
                  >
                    {t.disponible ? 'Disponible' : 'Indisponible'}
                  </button>
                </td>
                <td className="row-actions">
                  <button className="btn btn-ghost" onClick={() => ouvrir(t)}>Modifier</button>
                  <button
                    className="btn btn-danger-ghost"
                    onClick={() => window.confirm(`Supprimer ${t.prenom} ${t.nom} ?`) && action(() => api.supprimerTechnicien(t.id))}
                  >
                    Supprimer
                  </button>
                </td>
              </tr>
            ))}
            {liste.length === 0 && <tr><td colSpan={6} className="empty">Aucun technicien.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
}
