# Maison — Gestion hôtelière

Frontend React + TypeScript pour le backend Java existant. Interface française, dates européennes, devise TND. Identité configurable dans Paramètres. Le backend Java, son architecture et ses contrats sont conservés.

## Démarrer

Prérequis : Node.js 22.12+ et npm. Un runtime portable est présent dans `../.tools/node-v22.16.0-win-x64` sur cette machine, exclu du dépôt.

Depuis la racine du projet sous Windows :

```powershell
.\start-frontend.cmd
```

Ou avec Node installé :

```sh
cd frontend
npm ci
npm run dev
```

Ouvrir http://127.0.0.1:5173. Choisir le **Profil de démonstration** (Administrateur ou Réceptionniste), puis cliquer sur **Explorer la démonstration** pour tester sans backend et sans identifiants. La démonstration utilise exclusivement des données fictives, conserve les modifications dans sessionStorage et ne contacte pas le serveur. Elle est indiquée par une bannière permanente. Fermer l’onglet efface normalement cette session.

Pour les données réelles, lancer MySQL et le serveur Java selon le README racine, puis se connecter avec un compte existant. Ne pas utiliser les identifiants initiaux du README pour un déploiement réel sans les remplacer.

## API

Le serveur Vite transmet `/api` à `http://localhost:8080`. Pour changer la configuration, créer un fichier `.env.local` (les fichiers `.env` et leurs variantes sont exclus du dépôt) :

- `VITE_API_URL` : `/api/v1` par défaut, ou URL absolue de l’API.
- `API_PROXY_TARGET` : cible locale du proxy Vite, `http://localhost:8080` par défaut.

En production, servir `dist/` avec une réécriture des routes vers `index.html`. Configurer le reverse proxy `/api` ou une URL `VITE_API_URL` accessible par le navigateur. Le proxy Vite ne fait pas partie du build de production. Le backend configure déjà CORS ; utiliser HTTPS en production.

Les sessions utilisent les vrais tokens Bearer retournés par `/auth/login`, conservés dans sessionStorage. Les réponses 401 effacent la session. Les erreurs réseau, 403, 409 et erreurs serveur sont rendues dans les formulaires. Les requêtes expirent après 12 secondes. Les listes sont rafraîchies après mutation, au retour sur la fenêtre et périodiquement.

| Fonction | Contrats utilisés |
| --- | --- |
| Connexion / déconnexion | POST `/auth/login`, `/auth/logout` |
| Tableau de bord | GET `/rooms`, `/room-types`, `/customers`, `/reservations` ; indicateurs dérivés des mêmes listes |
| Chambres | GET/POST `/rooms`, PUT/DELETE `/rooms/{id}` |
| Disponibilités | GET `/rooms/availability?checkIn=…&checkOut=…` |
| Types | GET/POST `/room-types`, PUT `/room-types/{id}` |
| Clients | GET/POST `/customers`, PUT `/customers/{id}` |
| Réservations | GET/POST `/reservations`, PUT `/reservations/{id}` |
| Arrivée, départ, annulation | POST `/reservations/{id}/check-in`, `/check-out`, `/cancel` |

L’historique client est filtré depuis la liste typée des réservations déjà chargée : l’endpoint historique du backend renvoie un modèle différent du DTO de liste. Le prix définitif est toujours celui retourné par le backend. Le formulaire accepte plusieurs chambres. La modification d’une réservation conserve les chambres et le client car le backend ne prend en charge que les dates, occupants et notes à la modification.

## Fonctionnalités

- Dashboard éditorial avec six indicateurs, prévision d’occupation fondée sur les réservations, arrivées/départs et état des chambres.
- Les indicateurs, le graphique et la grille sont recalculés après chaque mutation et lors d’un changement de jour. Les anciennes valeurs de synthèse stockées dans une session de démonstration sont ignorées.
- Une chambre réservée pour la nuit apparaît « Réservée » ; elle devient « Occupée » après l’arrivée et « À nettoyer » après le départ. Une réservation future modifie la prévision aux dates concernées. Les compteurs d’arrivées et de départs indiquent les opérations restantes du jour.
- En mode API, la réponse d’une modification réussie met immédiatement à jour le cache, puis les listes sont relues sur le serveur. En démonstration, les modifications sont conservées dans la session et les totaux sont recalculés au rechargement. L’endpoint Java `/dashboard/summary` reste disponible pour les autres clients.
- Chambres en grille/tableau, recherche, types, état de ménage, tri, pagination, création, modification et désactivation.
- Réservations avec recherche, statut, date de présence, tri, pagination, détails, création en trois étapes, modification, annulation et confirmations d’arrivée/départ.
- Calendrier opérationnel par chambre, jour/semaine/mois, navigation, détail au clic et signalement des chevauchements. Le départ est exclusif.
- Clients : recherche, création, modification, fiche et historique.
- Types de chambres : création, modification et activation.
- Opérations du jour et suivi des chambres à nettoyer/en maintenance.
- Personnalisation locale du nom de marque, recherche globale, navigation réduite et tiroir mobile.
- Dialogues Radix accessibles, formulaires React Hook Form/Zod, animations Motion respectant les préférences de mouvement réduit.

## Limites connues du backend

- Aucun endpoint de gestion du personnel. La rubrique Utilisateurs affiche explicitement l’intégration en attente ; elle n’invente aucune action.
- `Router.java` laisse actuellement l’authentification optionnelle et n’applique pas d’autorisation par rôle. Le frontend masque les commandes administratives aux réceptionnistes, mais **cela ne remplace pas une autorisation serveur**. Cette protection doit être ajoutée avant une mise en production.
- `ReservationService.update` et `ReservationDAO.update` ne verrouillent pas et ne valident pas atomiquement les chevauchements lors d’une modification de dates. Le frontend relit les réservations pour bloquer les conflits déjà visibles. Deux modifications simultanées peuvent néanmoins entrer en conflit : une transaction serveur est nécessaire pour garantir l’invariant.
- Pas d’historique d’occupation exposé : le graphique affiche une **prévision à sept jours**, pas des tendances historiques inventées.
- L’API ne fournit pas d’heure d’arrivée prévue ; les tableaux utilisent les dates.
- La création d’une chambre est toujours CLEAN côté serveur. Le champ ménage est proposé uniquement en modification.
- Le serveur doit être disponible pour tester les parcours réels. Aucun backend Java n’était actif sur le port 8080 lors de l’implémentation ; les parcours MySQL réels n’ont donc pas été vérifiés.

## Qualité et commandes

```sh
npm run build      # TypeScript strict + build Vite
npm run lint       # ESLint + règles des hooks
npm test           # Règles de dates et disponibilité
npm run test:e2e   # Navigation, mobile, formulaires, réservation, accueil, calendrier
npm audit
```

Les tests Playwright utilisent Microsoft Edge installé à son emplacement Windows par défaut. Pour un autre système, adapter `launchOptions.executablePath` dans `playwright.config.ts` ou utiliser un navigateur Playwright installé. Les captures desktop/mobile sont produites dans `artifacts/`, exclu du dépôt.

## Structure

- `src/lib/api.ts` : client HTTP et sessions.
- `src/lib/store.tsx` : TanStack Query, mutations et mode démo isolé.
- `src/lib/domain.ts` : disponibilité, dates, montants et statuts.
- `src/components/ui.tsx` : primitives accessibles, composants et variantes de boutons inspirés des fondations shadcn/ui.
- `src/components/forms.tsx` : formulaires validés et confirmations.
- `src/pages/` : dashboard, calendrier, modules de gestion.
- `src/styles.css` : tokens, composition, responsive, mouvement réduit.

Aucun service cloud n’est nécessaire. Aucun déploiement public n’a été effectué.

Photos d’ambiance : Unsplash (`photo-1600210492486-724fe5c67fb0`, `photo-1611892440504-42a792e24d32`), stockées localement dans `public/images/`. La photo des cartes est une illustration, pas une photographie des chambres réelles. Polices DM Sans et DM Serif Display via Google Fonts, avec repli sans/serif si le réseau est absent.
