import { hebergements } from '../../data/mockData';

const LOGEMENTS_KEY = 'hergo_offline_logements_v2';
const RESERVATIONS_KEY = 'hergo_offline_reservations';
const USERS_KEY = 'hergo_offline_users';

export const isServerOfflineError = (error: unknown): boolean =>
  error instanceof Error &&
  error.message === 'Impossible de joindre le serveur. Vérifiez votre connexion.';

const readList = <T>(key: string, seed: () => T[]): T[] => {
  try {
    const raw = localStorage.getItem(key);
    if (raw) {
      const parsed = JSON.parse(raw);
      if (Array.isArray(parsed)) return parsed as T[];
    }
  } catch {
    // ignore corrupted localStorage and re-seed
  }
  const initial = seed();
  writeList(key, initial);
  return initial;
};

const writeList = <T>(key: string, items: T[]): void => {
  try {
    localStorage.setItem(key, JSON.stringify(items));
  } catch {
    // ignore storage quota errors
  }
};

const seedLogements = (): Record<string, unknown>[] =>
  hebergements.map((h) => ({
    id: h.id,
    titre: h.name,
    name: h.name,
    type: h.type,
    ville: h.location,
    location: h.location,
    prixJour: h.pricePerNight,
    prixParNuit: h.pricePerNight,
    pricePerNight: h.pricePerNight,
    noteMoyenne: h.rating,
    rating: h.rating,
    nombreAvis: h.reviewCount,
    reviewCount: h.reviewCount,
    images: h.image ? [h.image] : [],
    image: h.image,
    equipements: h.equipments,
    equipments: h.equipments,
    statut: 'PUBLIE',
  }));

export const offlineStore = {
  getLogements: (): Record<string, unknown>[] =>
    readList(LOGEMENTS_KEY, seedLogements),

  getLogementById: (id: string | number): Record<string, unknown> | undefined =>
    offlineStore.getLogements().find((item) => String(item.id) === String(id)),

  createLogement: (data: unknown): Record<string, unknown> => {
    const list = offlineStore.getLogements();
    const nextId =
      list.reduce((max, item) => Math.max(max, Number(item.id) || 0), 0) + 1;
    const payload = (data && typeof data === 'object' ? data : {}) as Record<string, unknown>;
    const created: Record<string, unknown> = {
      ...payload,
      id: nextId,
      statut: payload.statut || 'PUBLIE',
      createdAt: new Date().toISOString(),
    };
    writeList(LOGEMENTS_KEY, [created, ...list]);
    return created;
  },

  updateLogement: (id: string | number, data: unknown): Record<string, unknown> => {
    const list = offlineStore.getLogements();
    const payload = (data && typeof data === 'object' ? data : {}) as Record<string, unknown>;
    let updatedItem: Record<string, unknown> = { id, ...payload };
    const next = list.map((item) => {
      if (String(item.id) !== String(id)) return item;
      updatedItem = { ...item, ...payload, id: item.id };
      return updatedItem;
    });
    writeList(LOGEMENTS_KEY, next);
    return updatedItem;
  },

  deleteLogement: (id: string | number): { deleted: boolean } => {
    const list = offlineStore.getLogements();
    writeList(
      LOGEMENTS_KEY,
      list.filter((item) => String(item.id) !== String(id))
    );
    return { deleted: true };
  },

  getReservations: (): Record<string, unknown>[] =>
    readList(RESERVATIONS_KEY, () => []),

  getReservationById: (id: string | number): Record<string, unknown> | undefined =>
    offlineStore.getReservations().find((item) => String(item.id) === String(id)),

  createReservation: (data: unknown): Record<string, unknown> => {
    const list = offlineStore.getReservations();
    const nextId =
      list.reduce((max, item) => Math.max(max, Number(item.id) || 0), 0) + 1;
    const payload = (data && typeof data === 'object' ? data : {}) as Record<string, unknown>;
    const created: Record<string, unknown> = {
      ...payload,
      id: nextId,
      statut: payload.statut || 'EN_ATTENTE',
      createdAt: new Date().toISOString(),
    };
    writeList(RESERVATIONS_KEY, [created, ...list]);
    return created;
  },

  updateReservationStatus: (
    id: string | number,
    statut: string
  ): Record<string, unknown> => {
    const list = offlineStore.getReservations();
    let updatedItem: Record<string, unknown> = { id, statut };
    const next = list.map((item) => {
      if (String(item.id) !== String(id)) return item;
      updatedItem = { ...item, statut };
      return updatedItem;
    });
    writeList(RESERVATIONS_KEY, next);
    return updatedItem;
  },

  deleteReservation: (id: string | number): { deleted: boolean } => {
    const list = offlineStore.getReservations();
    writeList(
      RESERVATIONS_KEY,
      list.filter((item) => String(item.id) !== String(id))
    );
    return { deleted: true };
  },

  registerUser: (data: {
    name: string;
    email: string;
    password: string;
    role: string;
    phone?: string;
  }): { user: Record<string, unknown>; token: string } => {
    const users = readList<Record<string, unknown>>(USERS_KEY, () => []);
    const nextId =
      users.reduce((max, u) => Math.max(max, Number(u.id) || 0), 0) + 1;
    const user: Record<string, unknown> = {
      id: nextId,
      name: data.name,
      email: data.email,
      role: data.role || 'VOYAGEUR',
      phone: data.phone,
    };
    writeList(USERS_KEY, [...users, user]);
    const token = `offline-token-${nextId}`;
    return { user, token };
  },

  loginUser: (data: {
    email: string;
    password: string;
  }): { user: Record<string, unknown>; token: string } => {
    const users = readList<Record<string, unknown>>(USERS_KEY, () => []);
    const existing = users.find(
      (u) => String(u.email).toLowerCase() === data.email.toLowerCase()
    );
    const user: Record<string, unknown> = existing || {
      id: 1,
      name: data.email.split('@')[0] || 'Utilisateur',
      email: data.email,
      role: 'VOYAGEUR',
    };
    const token = `offline-token-${user.id}`;
    return { user, token };
  },

  getCurrentUser: (): Record<string, unknown> | null => {
    try {
      const raw = localStorage.getItem('hergoUser');
      return raw ? (JSON.parse(raw) as Record<string, unknown>) : null;
    } catch {
      return null;
    }
  },
};
