import { beforeEach, describe, expect, it, vi } from 'vitest';
import { authApi, logementsApi, reservationsApi } from './api';

// Mock de fetch : aucune requête réseau réelle pendant les tests
const fetchMock = vi.fn();
globalThis.fetch = fetchMock as unknown as typeof fetch;

describe('API Tests', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    localStorage.clear();
  });

  describe('authApi', () => {
    it('devrait inscrire un utilisateur avec succès', async () => {
      const mockResponse = {
        user: {
          id: 1,
          name: 'John Doe',
          email: 'john@example.com',
          role: 'Voyageur'
        },
        token: 'mockToken'
      };

      fetchMock.mockResolvedValueOnce({
        ok: true,
        json: async () => mockResponse
      });

      const result = await authApi.register({
        name: 'John Doe',
        email: 'john@example.com',
        password: 'Password123!',
        role: 'VOYAGEUR',
        phone: '+221770000000'
      });

      expect(fetchMock).toHaveBeenCalledWith(
        'http://localhost:5000/api/auth/register',
        expect.objectContaining({
          method: 'POST',
          headers: expect.objectContaining({
            'Content-Type': 'application/json'
          }),
          body: JSON.stringify({
            name: 'John Doe',
            email: 'john@example.com',
            password: 'Password123!',
            role: 'VOYAGEUR',
            phone: '+221770000000'
          })
        })
      );
      expect(result).toEqual(mockResponse);
    });

    it('devrait connecter un utilisateur avec succès', async () => {
      const mockResponse = {
        user: {
          id: 1,
          name: 'John Doe',
          email: 'john@example.com',
          role: 'Voyageur'
        },
        token: 'mockToken'
      };

      fetchMock.mockResolvedValueOnce({
        ok: true,
        json: async () => mockResponse
      });

      const result = await authApi.login({
        email: 'john@example.com',
        password: 'Password123!'
      });

      expect(fetchMock).toHaveBeenCalledWith(
        'http://localhost:5000/api/auth/login',
        expect.objectContaining({
          method: 'POST',
          headers: expect.objectContaining({
            'Content-Type': 'application/json'
          }),
          body: JSON.stringify({
            email: 'john@example.com',
            password: 'Password123!'
          })
        })
      );
      expect(result).toEqual(mockResponse);
    });

    it('devrait gérer les erreurs de connexion', async () => {
      fetchMock.mockResolvedValueOnce({
        ok: false,
        status: 401,
        json: async () => ({ message: 'Email ou mot de passe incorrect' })
      });

      await expect(authApi.login({
        email: 'wrong@example.com',
        password: 'WrongPassword'
      })).rejects.toThrow('Email ou mot de passe incorrect');
    });
  });

  describe('logementsApi', () => {
    it('devrait récupérer tous les logements', async () => {
      const mockLogements = [
        {
          id: 1,
          titre: 'Appartement Paris',
          description: 'Bel appartement',
          prixJour: 100,
          capacite: 4,
          ville: 'Paris',
          pays: 'France',
          statut: 'PUBLIE'
        },
        {
          id: 2,
          titre: 'Maison Lyon',
          description: 'Grande maison',
          prixJour: 150,
          capacite: 6,
          ville: 'Lyon',
          pays: 'France',
          statut: 'PUBLIE'
        }
      ];

      fetchMock.mockResolvedValueOnce({
        ok: true,
        json: async () => mockLogements
      });

      const result = await logementsApi.getAll();

      expect(fetchMock).toHaveBeenCalledWith(
        'http://localhost:5000/api/logements',
        expect.objectContaining({
          method: 'GET',
          headers: expect.objectContaining({
            'Content-Type': 'application/json'
          })
        })
      );
      expect(result).toEqual(mockLogements);
    });

    it('devrait récupérer un logement par ID', async () => {
      const mockLogement = {
        id: 1,
        titre: 'Appartement Paris',
        description: 'Bel appartement',
        prixJour: 100,
        capacite: 4,
        ville: 'Paris',
        pays: 'France',
        statut: 'PUBLIE'
      };

      fetchMock.mockResolvedValueOnce({
        ok: true,
        json: async () => mockLogement
      });

      const result = await logementsApi.getById(1);

      expect(fetchMock).toHaveBeenCalledWith(
        'http://localhost:5000/api/logements/1',
        expect.objectContaining({
          method: 'GET',
          headers: expect.objectContaining({
            'Content-Type': 'application/json'
          })
        })
      );
      expect(result).toEqual(mockLogement);
    });

    it('devrait créer un logement avec succès', async () => {
      const newLogement = {
        titre: 'Nouveau Appartement',
        description: 'Description du nouvel appartement',
        prixJour: 120,
        capacite: 3,
        adresse: '123 Rue Example',
        ville: 'Marseille',
        pays: 'France',
        longitude: 5.3698,
        latitude: 43.2965,
        statut: 'BROUILLON'
      };

      const mockResponse = {
        id: 3,
        ...newLogement,
        idProprietaire: 1
      };

      fetchMock.mockResolvedValueOnce({
        ok: true,
        json: async () => mockResponse
      });

      const result = await logementsApi.create(newLogement);

      expect(fetchMock).toHaveBeenCalledWith(
        'http://localhost:5000/api/logements',
        expect.objectContaining({
          method: 'POST',
          headers: expect.objectContaining({
            'Content-Type': 'application/json'
          }),
          body: JSON.stringify(newLogement)
        })
      );
      expect(result).toEqual(mockResponse);
    });
  });

  describe('reservationsApi', () => {
    it('devrait récupérer toutes les réservations', async () => {
      const mockReservations = [
        {
          id: 1,
          idVoyageur: 2,
          idLogement: 1,
          dateDebut: '2024-01-01',
          dateFin: '2024-01-05',
          nombrePersonnes: 2,
          prixTotal: 400,
          statut: 'CONFIRME',
          firstName: 'John',
          lastName: 'Doe',
          titre: 'Appartement Paris',
          ville: 'Paris',
          pays: 'France'
        }
      ];

      fetchMock.mockResolvedValueOnce({
        ok: true,
        json: async () => mockReservations
      });

      const result = await reservationsApi.getAll();

      expect(fetchMock).toHaveBeenCalledWith(
        'http://localhost:5000/api/reservations',
        expect.objectContaining({
          method: 'GET',
          headers: expect.objectContaining({
            'Content-Type': 'application/json'
          })
        })
      );
      expect(result).toEqual(mockReservations);
    });

    it('devrait créer une réservation avec succès', async () => {
      const newReservation = {
        idLogement: 1,
        dateDebut: '2024-06-01',
        dateFin: '2024-06-05',
        nombrePersonnes: 2
      };

      const mockResponse = {
        id: 1,
        idVoyageur: 2,
        ...newReservation,
        prixTotal: 400,
        statut: 'EN_ATTENTE'
      };

      fetchMock.mockResolvedValueOnce({
        ok: true,
        json: async () => mockResponse
      });

      const result = await reservationsApi.create(newReservation);

      expect(fetchMock).toHaveBeenCalledWith(
        'http://localhost:5000/api/reservations',
        expect.objectContaining({
          method: 'POST',
          headers: expect.objectContaining({
            'Content-Type': 'application/json'
          }),
          body: JSON.stringify(newReservation)
        })
      );
      expect(result).toEqual(mockResponse);
    });

    it('devrait annuler une réservation avec succès', async () => {
      const mockResponse = {
        id: 1,
        statut: 'ANNULE'
      };

      fetchMock.mockResolvedValueOnce({
        ok: true,
        json: async () => mockResponse
      });

      const result = await reservationsApi.cancel(1);

      expect(fetchMock).toHaveBeenCalledWith(
        'http://localhost:5000/api/reservations/1/cancel',
        expect.objectContaining({
          method: 'PUT',
          headers: expect.objectContaining({
            'Content-Type': 'application/json'
          })
        })
      );
      expect(result).toEqual(mockResponse);
    });
  });

  // Format renvoyé par le backend Spring Boot : listes et objets enveloppés
  describe('format des réponses Spring', () => {
    it('devrait extraire la liste enveloppée { logements: [...] }', async () => {
      const logements = [{ id: 1, titre: 'Villa avec piscine à Saly', prixJour: 90000 }];
      fetchMock.mockResolvedValueOnce({ ok: true, status: 200, json: async () => ({ logements }) });

      await expect(logementsApi.getAll()).resolves.toEqual(logements);
    });

    it("devrait extraire l'objet enveloppé { message, logement }", async () => {
      const logement = { id: 7, titre: 'Studio au Plateau', statut: 'EN_ATTENTE' };
      fetchMock.mockResolvedValueOnce({
        ok: true, status: 201, json: async () => ({ message: 'Logement créé', logement }),
      });

      await expect(logementsApi.create({ titre: 'Studio au Plateau' })).resolves.toEqual(logement);
    });

    it("devrait afficher le message d'erreur métier renvoyé par l'API", async () => {
      fetchMock.mockResolvedValueOnce({
        ok: false, status: 400,
        json: async () => ({ status: 400, message: 'Ce logement n\'est pas disponible pour les dates sélectionnées.' }),
      });

      await expect(logementsApi.create({})).rejects.toThrow('pas disponible');
    });

    it('devrait envoyer le token JWT stocké', async () => {
      localStorage.setItem('hergoToken', 'jwt-de-test');
      fetchMock.mockResolvedValueOnce({ ok: true, status: 200, json: async () => ({ logements: [] }) });

      await logementsApi.getMyLogements();

      expect(fetchMock).toHaveBeenCalledWith(
        'http://localhost:5000/api/logements/me',
        expect.objectContaining({
          headers: expect.objectContaining({ Authorization: 'Bearer jwt-de-test' }),
        })
      );
    });
  });
});
