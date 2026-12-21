import { useEffect, useState } from 'react';
import { reservationsApi } from '../core/api/api';

/** Réservation reçue par l'hôte, au format d'affichage des pages hôte. */
export interface HostReservation {
  id: number;
  villaName: string;
  voyageur: string;
  avatar: string;
  dateArrivee: string;
  dateDepart: string;
  nuits: number;
  prixTotal: number;
  montant: string;
  status: 'confirmée' | 'en attente' | 'annulée' | 'terminée';
  image: string;
}

interface ApiReservation {
  id: number;
  dateDebut: string;
  dateFin: string;
  prixTotal: number;
  statut: 'EN_ATTENTE' | 'CONFIRME' | 'ANNULE' | 'TERMINE';
  titre: string;
  firstName: string;
  lastName: string;
  voyageur?: { avatar?: string | null };
  logement?: { images?: { url: string }[] };
}

const MONTHS = ['Jan', 'Fév', 'Mar', 'Avr', 'Mai', 'Juin', 'Juil', 'Août', 'Sep', 'Oct', 'Nov', 'Déc'];
const STATUS: Record<ApiReservation['statut'], HostReservation['status']> = {
  EN_ATTENTE: 'en attente',
  CONFIRME: 'confirmée',
  ANNULE: 'annulée',
  TERMINE: 'terminée',
};

// "2026-03-15" → "15 Mar 2026" (format lu par le calendrier)
const formatDate = (iso: string) => {
  const [y, m, d] = iso.split('-').map(Number);
  return `${d} ${MONTHS[m - 1]} ${y}`;
};

const nights = (from: string, to: string) =>
  Math.round((new Date(to).getTime() - new Date(from).getTime()) / 86_400_000);

const toHostReservation = (r: ApiReservation): HostReservation => {
  const voyageur = `${r.firstName} ${r.lastName}`.trim();
  return {
    id: r.id,
    villaName: r.titre,
    voyageur,
    avatar: r.voyageur?.avatar || `https://ui-avatars.com/api/?name=${encodeURIComponent(voyageur)}`,
    dateArrivee: formatDate(r.dateDebut),
    dateDepart: formatDate(r.dateFin),
    nuits: nights(r.dateDebut, r.dateFin),
    prixTotal: r.prixTotal,
    montant: `${r.prixTotal.toLocaleString('fr-FR')} FCFA`,
    status: STATUS[r.statut],
    image: r.logement?.images?.[0]?.url || 'https://picsum.photos/seed/hergo-placeholder/400/300',
  };
};

/** Réservations reçues par l'hôte connecté (l'API filtre selon le rôle). */
export const useHostReservations = () => {
  const [reservations, setReservations] = useState<HostReservation[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    reservationsApi.getAll()
      .then((data) => setReservations((data as ApiReservation[]).map(toHostReservation)))
      .catch((err: Error) => setError(err.message || 'Impossible de charger les réservations.'))
      .finally(() => setLoading(false));
  }, []);

  return { reservations, loading, error };
};
