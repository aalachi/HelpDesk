export type Statut = 'OUVERT' | 'EN_COURS' | 'EN_ATTENTE' | 'RESOLU' | 'FERME';
export type Priorite = 'BASSE' | 'MOYENNE' | 'HAUTE' | 'CRITIQUE';
export type Categorie = 'RESEAU' | 'MATERIEL' | 'LOGICIEL' | 'SECURITE' | 'MESSAGERIE';
export type TypeAction =
  | 'CREATION'
  | 'MODIFICATION'
  | 'CHANGEMENT_PRIORITE'
  | 'CHANGEMENT_CATEGORIE'
  | 'CHANGEMENT_STATUT'
  | 'ASSIGNATION'
  | 'COMMENTAIRE';

export const STATUTS: Statut[] = ['OUVERT', 'EN_COURS', 'EN_ATTENTE', 'RESOLU', 'FERME'];
export const PRIORITES: Priorite[] = ['BASSE', 'MOYENNE', 'HAUTE', 'CRITIQUE'];
export const CATEGORIES: Categorie[] = ['RESEAU', 'MATERIEL', 'LOGICIEL', 'SECURITE', 'MESSAGERIE'];

export const LIBELLES: Record<string, string> = {
  OUVERT: 'Ouvert',
  EN_COURS: 'En cours',
  EN_ATTENTE: 'En attente',
  RESOLU: 'Résolu',
  FERME: 'Fermé',
  BASSE: 'Basse',
  MOYENNE: 'Moyenne',
  HAUTE: 'Haute',
  CRITIQUE: 'Critique',
  RESEAU: 'Réseau',
  MATERIEL: 'Matériel',
  LOGICIEL: 'Logiciel',
  SECURITE: 'Sécurité',
  MESSAGERIE: 'Messagerie',
  CREATION: 'Création',
  MODIFICATION: 'Modification',
  CHANGEMENT_PRIORITE: 'Priorité modifiée',
  CHANGEMENT_CATEGORIE: 'Catégorie modifiée',
  CHANGEMENT_STATUT: 'Statut modifié',
  ASSIGNATION: 'Assignation',
  COMMENTAIRE: 'Commentaire',
};

export const libelle = (v?: string | null) => (v ? (LIBELLES[v] ?? v) : '—');

export interface TechnicienResume {
  id: number;
  nomComplet: string;
  specialite: Categorie;
}

export interface Ticket {
  id: number;
  titre: string;
  description: string;
  priorite: Priorite;
  statut: Statut;
  categorie: Categorie;
  demandeur: string;
  technicien?: TechnicienResume;
  transitionsPossibles: Statut[];
  dateCreation: string;
  dateMiseAJour?: string;
  dateResolution?: string;
}

export interface Technicien {
  id: number;
  nom: string;
  prenom: string;
  email: string;
  telephone?: string;
  specialite: Categorie;
  disponible: boolean;
  ticketsActifs: number;
}

export interface Commentaire {
  id: number;
  auteur: string;
  contenu: string;
  dateCreation: string;
}

export interface Historique {
  id: number;
  action: TypeAction;
  ancienneValeur?: string;
  nouvelleValeur?: string;
  date: string;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface Statistiques {
  total: number;
  parStatut: Record<Statut, number>;
  parPriorite: Record<Priorite, number>;
  actifsNonAssignes: number;
  techniciensDisponibles: number;
}

export interface ApiError {
  status: number;
  message: string;
  fieldErrors?: Record<string, string>;
}
