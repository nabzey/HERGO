# Données de démonstration HERGO

Jeu de données **fictif** pour tester l'application à la main et préparer la soutenance.
Aucune donnée réelle : noms, emails, téléphones et photos sont inventés.

## Activation

Le jeu de données est créé au démarrage **uniquement si la base est vide** et si
`APP_SEED_ENABLED=true` :

- avec Docker en local (`docker compose up --build`) : activé par défaut ;
- sans Docker (`mvn spring-boot:run`) : mettre `APP_SEED_ENABLED=true` dans `hergo-back-spring/.env` ;
- en production (`docker-compose.prod.yaml`) : **jamais activé**.

Pour repartir de zéro : `docker compose down -v` (supprime la base locale), puis relancer.

## Comptes

Tous les comptes utilisent le même mot de passe de démonstration : `Hergo@Demo2026`
(modifiable avec la variable `SEED_PASSWORD`).

| Rôle | Email | Profil |
|---|---|---|
| Administrateur | admin@hergo.sn | Mariama Ba |
| Hôte | awa.diop@hergo.sn | 4 logements à Dakar et au Lac Rose |
| Hôte | ibrahima.ndiaye@hergo.sn | 3 logements (Saint-Louis, Lompoul, Thiès) |
| Hôte | khady.sarr@hergo.sn | 3 logements sur la Petite-Côte et en Casamance |
| Voyageur | moussa.fall@hergo.sn | 3 réservations, 2 favoris, 1 réclamation |
| Voyageur | fatou.sow@hergo.sn | 2 réservations, 1 réclamation résolue |
| Voyageur | cheikh.gueye@hergo.sn | 2 réservations |
| Voyageur | aminata.faye@hergo.sn | 2 réservations dont 1 annulée |
| Voyageur **suspendu** | ousmane.diallo@hergo.sn | La connexion doit être refusée |

## Contenu

| Élément | Quantité | Détail |
|---|---|---|
| Logements | 10 | 7 publiés, 1 en attente de validation, 1 brouillon, 1 refusé |
| Réservations | 9 | 3 terminées, 2 confirmées, 3 en attente, 1 annulée (dates calculées à partir du jour du démarrage) |
| Paiements simulés | 5 | Wave et Orange Money, dont 1 acompte de 30 % |
| Avis | 3 | Uniquement sur des séjours terminés |
| Favoris | 5 | |
| Réclamations | 3 | En attente, en traitement, résolue |
| Notifications | 7 | Lues et non lues |

## Scénarios de test suggérés

| Exigence | Scénario | Compte |
|---|---|---|
| EF-03 | Rechercher « Saly » ou filtrer par prix : seules les annonces publiées apparaissent | sans compte |
| EF-05 / EF-10 | Valider l'annonce « Case à impluvium au Cap Skirring » | admin |
| EF-06 / EF-08 | Réserver « Chambre d'hôte sur l'île de Ngor », puis payer par Wave | aminata |
| EF-07 | Réserver la villa de Saly sur les dates de la réservation confirmée de Moussa : refus attendu | fatou |
| EF-11 | Se connecter avec le compte suspendu : refus attendu | ousmane |
| EF-12 | Consulter le tableau de bord et les revenus | admin |
| ENF-01 | Ouvrir `/admin` avec un compte voyageur : accès refusé | moussa |
