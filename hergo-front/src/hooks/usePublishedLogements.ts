import { useEffect, useState } from 'react';
import { logementsApi } from '../core/api/api';
import type { Equipment, Hebergement, HebergementType } from '../data/mockData';

interface ApiLogement {
  id: number;
  titre: string;
  ville: string;
  pays: string;
  prixJour: number;
  rating: number | null;
  reviewCount: number;
  images?: { url: string }[];
  equipements?: { nom: string }[];
}

const PLACEHOLDER_IMAGE = 'https://picsum.photos/seed/hergo-placeholder/800/600';

// Le type n'est pas stocké en base : il est déduit du titre de l'annonce
const typeOf = (titre: string): HebergementType => {
  const t = titre.toLowerCase();
  if (/villa|maison|case|bungalow|lodge/.test(t)) return 'Villa';
  if (/appartement|studio/.test(t)) return 'Appartement';
  if (/chambre/.test(t)) return 'Chambre';
  if (/hôtel|hotel/.test(t)) return 'Hôtel';
  return 'Autre';
};

// Rapproche les équipements saisis librement des filtres de la page
const EQUIPMENT_KEYWORDS: [RegExp, Equipment][] = [
  [/piscine/i, 'piscine'],
  [/wi-?fi/i, 'wifi'],
  [/parking/i, 'parking'],
  [/cuisine/i, 'cuisine'],
  [/climatisation/i, 'climatisation'],
  [/machine/i, 'machine_a_laver'],
  [/bar\b/i, 'bar'],
  [/terrasse/i, 'terrasse'],
  [/jardin/i, 'jardin'],
  [/ménage|menage/i, 'service_menage'],
];

const toHebergement = (l: ApiLogement): Hebergement => ({
  id: l.id,
  type: typeOf(l.titre),
  name: l.titre,
  location: `${l.ville}, ${l.pays}`,
  rating: l.rating ?? 0,
  reviewCount: l.reviewCount ?? 0,
  pricePerNight: l.prixJour,
  image: l.images?.[0]?.url || PLACEHOLDER_IMAGE,
  isFavorite: false,
  equipments: EQUIPMENT_KEYWORDS
    .filter(([re]) => (l.equipements || []).some((e) => re.test(e.nom)))
    .map(([, eq]) => eq),
});

/** Logements publiés, chargés depuis l'API (recherche publique). */
export const usePublishedLogements = () => {
  const [logements, setLogements] = useState<Hebergement[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    logementsApi.getAll()
      .then((data) => setLogements((data as ApiLogement[]).map(toHebergement)))
      .catch((err: Error) => setError(err.message || 'Impossible de charger les logements.'))
      .finally(() => setLoading(false));
  }, []);

  return { logements, loading, error };
};
