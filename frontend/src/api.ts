import type { ApiError, Commentaire, Historique, Page, Statistiques, Technicien, Ticket } from './types';

export class ApiException extends Error {
  constructor(public readonly error: ApiError) {
    super(error.message);
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`/api${path}`, {
    ...init,
    headers: { 'Content-Type': 'application/json', ...init?.headers },
  });
  if (!res.ok) {
    let body: ApiError = { status: res.status, message: `Erreur ${res.status}` };
    try {
      body = await res.json();
    } catch {
      /* corps non JSON */
    }
    throw new ApiException(body);
  }
  return res.status === 204 ? (undefined as T) : res.json();
}

const json = (method: string, body: unknown): RequestInit => ({ method, body: JSON.stringify(body) });

export interface TicketQuery {
  statut?: string;
  priorite?: string;
  categorie?: string;
  technicienId?: string;
  nonAssigne?: boolean;
  q?: string;
  page?: number;
  size?: number;
}

function queryString(params: object): string {
  const qs = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '' && v !== false) qs.set(k, String(v));
  });
  const s = qs.toString();
  return s ? `?${s}` : '';
}

export const api = {
  tickets: (q: TicketQuery) => request<Page<Ticket>>(`/tickets${queryString(q)}`),
  ticket: (id: number) => request<Ticket>(`/tickets/${id}`),
  creerTicket: (body: unknown) => request<Ticket>('/tickets', json('POST', body)),
  modifierTicket: (id: number, body: unknown) => request<Ticket>(`/tickets/${id}`, json('PUT', body)),
  supprimerTicket: (id: number) => request<void>(`/tickets/${id}`, { method: 'DELETE' }),
  changerStatut: (id: number, body: { statut: string; commentaire?: string; auteur?: string }) =>
    request<Ticket>(`/tickets/${id}/statut`, json('PATCH', body)),
  assigner: (id: number, technicienId: number) =>
    request<Ticket>(`/tickets/${id}/assignation`, json('PATCH', { technicienId })),
  eligibles: (id: number) => request<Technicien[]>(`/tickets/${id}/techniciens-eligibles`),
  commentaires: (id: number) => request<Commentaire[]>(`/tickets/${id}/commentaires`),
  commenter: (id: number, body: { auteur: string; contenu: string }) =>
    request<Commentaire>(`/tickets/${id}/commentaires`, json('POST', body)),
  historique: (id: number) => request<Historique[]>(`/tickets/${id}/historique`),

  techniciens: (q: { specialite?: string; disponible?: string } = {}) =>
    request<Technicien[]>(`/techniciens${queryString(q)}`),
  creerTechnicien: (body: unknown) => request<Technicien>('/techniciens', json('POST', body)),
  modifierTechnicien: (id: number, body: unknown) => request<Technicien>(`/techniciens/${id}`, json('PUT', body)),
  disponibilite: (id: number, disponible: boolean) =>
    request<Technicien>(`/techniciens/${id}/disponibilite`, json('PATCH', { disponible })),
  supprimerTechnicien: (id: number) => request<void>(`/techniciens/${id}`, { method: 'DELETE' }),

  statistiques: () => request<Statistiques>('/statistiques'),
};

export const messageErreur = (e: unknown) =>
  e instanceof ApiException ? e.error.message : 'Impossible de joindre le serveur';

export const erreursChamps = (e: unknown) => (e instanceof ApiException ? (e.error.fieldErrors ?? {}) : {});

export const formatDate = (iso?: string) =>
  iso
    ? new Date(iso).toLocaleString('fr-FR', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' })
    : '—';
