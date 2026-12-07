import { useEffect, useState, type FormEvent, type ReactNode } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api, erreursChamps, messageErreur } from '../api';
import { Alert } from '../components/Alert';
import { CATEGORIES, libelle, PRIORITES, type Categorie, type Priorite } from '../types';

interface Champs {
  titre: string;
  description: string;
  priorite: Priorite;
  categorie: Categorie;
  demandeur: string;
}

const VIDE: Champs = { titre: '', description: '', priorite: 'MOYENNE', categorie: 'LOGICIEL', demandeur: '' };

export default function TicketForm() {
  const { id } = useParams();
  const edition = id !== undefined;
  const navigate = useNavigate();
  const [champs, setChamps] = useState<Champs>(VIDE);
  const [erreurs, setErreurs] = useState<Record<string, string>>({});
  const [erreur, setErreur] = useState<string | null>(null);
  const [envoi, setEnvoi] = useState(false);

  useEffect(() => {
    if (!edition) return;
    api
      .ticket(Number(id))
      .then((t) => setChamps({ titre: t.titre, description: t.description, priorite: t.priorite, categorie: t.categorie, demandeur: t.demandeur }))
      .catch((e) => setErreur(messageErreur(e)));
  }, [id, edition]);

  const set = <K extends keyof Champs>(k: K, v: Champs[K]) => setChamps((c) => ({ ...c, [k]: v }));

  const soumettre = async (e: FormEvent) => {
    e.preventDefault();
    setEnvoi(true);
    setErreurs({});
    setErreur(null);
    try {
      const t = edition
        ? await api.modifierTicket(Number(id), {
            titre: champs.titre,
            description: champs.description,
            priorite: champs.priorite,
            categorie: champs.categorie,
          })
        : await api.creerTicket(champs);
      navigate(`/tickets/${t.id}`);
    } catch (err) {
      setErreurs(erreursChamps(err));
      setErreur(messageErreur(err));
    } finally {
      setEnvoi(false);
    }
  };

  return (
    <>
      <header className="page-head">
        <div>
          <Link className="back" to={edition ? `/tickets/${id}` : '/tickets'}>← Retour</Link>
          <h1>{edition ? `Modifier le ticket #${id}` : 'Nouveau ticket'}</h1>
        </div>
      </header>
      <Alert message={erreur} onClose={() => setErreur(null)} />

      <form className="card form" onSubmit={soumettre} noValidate>
        <Champ label="Titre" erreur={erreurs.titre} aide="Entre 5 et 100 caractères">
          <input value={champs.titre} onChange={(e) => set('titre', e.target.value)} maxLength={100} required />
        </Champ>
        <Champ label="Description" erreur={erreurs.description} aide="Décrivez le symptôme, depuis quand, et qui est impacté">
          <textarea rows={5} value={champs.description} onChange={(e) => set('description', e.target.value)} maxLength={2000} required />
        </Champ>
        <div className="row">
          <Champ label="Priorité" erreur={erreurs.priorite}>
            <select value={champs.priorite} onChange={(e) => set('priorite', e.target.value as Priorite)}>
              {PRIORITES.map((p) => <option key={p} value={p}>{libelle(p)}</option>)}
            </select>
          </Champ>
          <Champ label="Catégorie" erreur={erreurs.categorie}>
            <select value={champs.categorie} onChange={(e) => set('categorie', e.target.value as Categorie)}>
              {CATEGORIES.map((c) => <option key={c} value={c}>{libelle(c)}</option>)}
            </select>
          </Champ>
        </div>
        {!edition && (
          <Champ label="Email du demandeur" erreur={erreurs.demandeur}>
            <input type="email" value={champs.demandeur} onChange={(e) => set('demandeur', e.target.value)} required />
          </Champ>
        )}
        <div className="actions">
          <button className="btn btn-primary" disabled={envoi}>
            {envoi ? 'Enregistrement…' : edition ? 'Enregistrer' : 'Créer le ticket'}
          </button>
        </div>
      </form>
    </>
  );
}

export function Champ({ label, erreur, aide, children }: { label: string; erreur?: string; aide?: string; children: ReactNode }) {
  return (
    <label className={`field ${erreur ? 'field-error' : ''}`}>
      <span className="field-label">{label}</span>
      {children}
      {erreur ? <span className="field-msg">{erreur}</span> : aide && <span className="field-help">{aide}</span>}
    </label>
  );
}
