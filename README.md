# Hotel Management System — Backend API REST

Application backend professionnelle développée en **Java 22** pur avec **HttpServer** natif, **JDBC**, **MySQL 8** et **Gson**, sans frameworks lourds (ni Spring Boot, ni Hibernate/JPA, ni Lombok), selon l'architecture en couches stricte enseignée.

---

## 1. Architecture du projet

Le projet respecte scrupuleusement le flux unidirectionnel suivant :

```text
Main → ApiServer → Router → Controller → Service → DAO → DatabaseConnection → MySQL
```

### Organisation des packages (`tn.gestionhotel.hotel`)

```text
src/main/java/tn/gestionhotel/hotel/
├── config/
│   └── DatabaseConnection.java       # Connexion MySQL, pool/driver, initialisation database.sql
├── controller/
│   ├── AuthController.java           # Endpoints d'authentification (login, logout)
│   ├── CustomerController.java       # Endpoints de gestion des clients
│   ├── DashboardController.java      # Endpoints des métriques & statistiques
│   ├── ReservationController.java   # Endpoints de gestion des réservations
│   ├── RoomController.java          # Endpoints de gestion des chambres
│   └── RoomTypeController.java      # Endpoints des types de chambres
├── dao/
│   ├── CustomerDAO.java             # Requêtes JDBC pour les clients
│   ├── ReservationDAO.java          # Requêtes JDBC & transactions atomiques avec verrouillage
│   ├── RoomDAO.java                 # Requêtes JDBC pour les chambres & disponibilités
│   ├── RoomTypeDAO.java             # Requêtes JDBC pour les types de chambres
│   └── UserDAO.java                 # Requêtes JDBC pour les utilisateurs (personnel)
├── dto/
│   ├── CustomerRequest.java         # DTO requête client
│   ├── DashboardResponse.java       # DTO réponse statistiques
│   ├── ErrorResponse.java           # DTO standardisé d'erreur JSON
│   ├── LoginRequest.java            # DTO requête login
│   ├── LoginResponse.java           # DTO réponse login avec token
│   ├── ReservationRequest.java      # DTO création/modification réservation
│   ├── ReservationResponse.java     # DTO réponse réservation détaillée
│   ├── RoomRequest.java             # DTO requête chambre
│   ├── RoomResponse.java            # DTO réponse chambre
│   └── RoomTypeRequest.java         # DTO requête type de chambre
├── exception/
│   ├── BusinessException.java       # 400 Bad Request (règles métier)
│   ├── ConflictException.java       # 409 Conflict (doublons, chevauchements de dates)
│   ├── ForbiddenException.java      # 403 Forbidden (droits insuffisants)
│   ├── ResourceNotFoundException.java # 404 Not Found (ressource inexistante)
│   └── UnauthorizedException.java   # 401 Unauthorized (session expirée / non authentifié)
├── model/
│   ├── Customer.java                # Entité Client
│   ├── Reservation.java             # Entité Réservation
│   ├── ReservationRoom.java         # Association Réservation ↔ Chambre avec tarif historique
│   ├── Room.java                    # Entité Chambre (CLEAN, DIRTY, MAINTENANCE)
│   ├── RoomType.java                # Entité Type de chambre (Standard, Deluxe, Suite)
│   └── User.java                    # Entité Utilisateur (ADMIN, RECEPTIONIST)
├── router/
│   └── Router.java                  # Routage HTTP, parsing JSON/URL, gestion centralisée des erreurs
├── service/
│   ├── AuthService.java             # Hachage BCrypt, validation login, gestion sessions
│   ├── CustomerService.java         # Logique métier clients
│   ├── DashboardService.java        # Calcul des indicateurs clés
│   ├── ReservationService.java      # Moteur de réservation, validation dates, montants, états
│   ├── RoomService.java             # Logique métier chambres & disponibilités
│   └── RoomTypeService.java         # Logique métier types de chambres
├── util/
│   └── JsonUtil.java                # Configuration Gson (LocalDate, LocalDateTime)
├── ApiServer.java                   # Serveur com.sun.net.httpserver.HttpServer & thread pool
└── Main.java                        # Point d'entrée, vérifications, injection des dépendances

src/main/resources/
└── database.sql                     # Schéma MySQL DDL complet et données d'amorçage

src/test/java/tn/gestionhotel/hotel/
├── ReservationLogicTest.java        # Tests unitaires des règles de chevauchement et montants
├── PasswordSecurityTest.java        # Tests unitaires de sécurité et hachage BCrypt
└── util/
    └── JsonUtilTest.java            # Tests unitaires de sérialisation JSON LocalDate/LocalDateTime

postman/
└── Hotel_Management_API.postman_collection.json # Collection Postman complète importable
```

---

## 2. Technologies & Dépendances

| Composant | Technologie / Version | Rôle |
|---|---|---|
| **Langage** | Java 22 | Syntaxe moderne (records, switch expressions, text blocks) |
| **Build & Packaging** | Apache Maven 3.9+ | Gestion des dépendances et compilation |
| **Serveur HTTP** | `com.sun.net.httpserver.HttpServer` | Serveur HTTP embarqué léger haute performance |
| **Sérialisation JSON** | Google Gson 2.11.0 | Conversion JSON ↔ DTO avec adaptateurs temporels |
| **Base de données** | MySQL 8.x | SGBD relationnel InnoDB |
| **Pilote JDBC** | MySQL Connector/J 8.4.0 | Communication native JDBC |
| **Sécurité** | jBCrypt 0.10.2 (`at.favre.lib:bcrypt`) | Hachage sécurisé des mots de passe (salage automatique) |
| **Tests** | JUnit 5 Jupiter 5.10.2 | Tests unitaires automatisés |

---

## 3. Prérequis

1. **Java JDK 22** (ou JDK 21+ compatible).
2. **Apache Maven** installé et accessible dans le `PATH`.
3. **MySQL Server 8.0+** actif.

---

## 4. Configuration de la base de données MySQL

Le système lit les identifiants depuis des **variables d'environnement** pour éviter de stocker des secrets en dur dans le code source :

| Variable d'environnement | Description | Valeur par défaut si omise |
|---|---|---|
| `DB_HOST` | Hôte du serveur MySQL | `localhost` |
| `DB_PORT` | Port du serveur MySQL | `3306` |
| `DB_NAME` | Nom de la base de données | `hotel_management` |
| `DB_USER` | Utilisateur MySQL (**obligatoire**) | *Aucune* (doit être fournie) |
| `DB_PASSWORD` | Mot de passe MySQL (**obligatoire**) | *Aucune* (doit être fournie) |

### Définir les variables d'environnement

**Sous Windows (PowerShell) :**
```powershell
$env:DB_USER="root"
$env:DB_PASSWORD="VotreMotDePasse"
$env:DB_HOST="localhost"
$env:DB_PORT="3306"
$env:DB_NAME="hotel_management"
```

**Sous Linux / macOS (Bash) :**
```bash
export DB_USER="root"
export DB_PASSWORD="VotreMotDePasse"
export DB_HOST="localhost"
export DB_PORT="3306"
export DB_NAME="hotel_management"
```

---

## 5. Initialisation automatique de la base

Le schéma est situé dans `src/main/resources/database.sql`.

Au démarrage, la méthode `DatabaseConnection.initializeSchema()` exécute automatiquement ce script, créant :
- La base `hotel_management` si elle n'existe pas.
- Les tables : `users`, `room_types`, `rooms`, `customers`, `reservations`, `reservation_rooms`.
- Les index de performance et contraintes d'intégrité (`FOREIGN KEY`, `CHECK`, `UNIQUE`).
- Les types de chambres initiaux (`Standard`, `Deluxe`, `Suite`).
- Le compte administrateur initial par défaut :
  - **Email :** `admin@hotel.tn`
  - **Mot de passe :** `Admin@123`

---

## 6. Commandes Maven

### Compilation du projet
```bash
mvn clean compile
```

### Exécution des tests unitaires
```bash
mvn test
```

### Packaging du JAR exécutable (Fat JAR avec dépendances)
```bash
mvn clean package
```
Le fichier JAR autonome est généré sous `target/hotel-management-1.0.0.jar`.

### Lancer l'application avec Maven
```bash
mvn compile exec:java -Dexec.mainClass="tn.gestionhotel.hotel.Main"
```

### Lancer l'application via le JAR empaqueté
```bash
java -jar target/hotel-management-1.0.0.jar
```

Le serveur démarre sur le port **`8080`**.

---

## 7. Règles métier et intégrité des données

### A. Règle de disponibilité et détection des conflits
Une chambre est indisponible si elle chevauche une réservation existante non annulée :
$$\text{existingCheckIn} < \text{newCheckOut} \quad\land\quad \text{existingCheckOut} > \text{newCheckIn}$$

- **Check-out exclusif :** Une chambre libérée le 22 peut être occupée par un autre client à partir du 22.
- **Réservations annulées :** Le statut `CANCELLED` libère immédiatement les chambres concernées.
- **Maintenance :** Une chambre au statut `MAINTENANCE` est exclue des disponibilités et ne peut être réservée.

### B. Gestion des accès concurrents et transactions
Pour empêcher la double réservation d'une même chambre par deux réceptionnistes simultanés :
1. Démarrage de la transaction JDBC : `conn.setAutoCommit(false)`.
2. Verrouillage pessimiste en base des chambres cibles :
   ```sql
   SELECT id FROM rooms WHERE id IN (?, ...) FOR UPDATE;
   ```
   *Les identifiants des chambres sont triés par ordre croissant avant le verrouillage pour éliminer tout risque d'interblocage (deadlock).*
3. Vérification immédiate de la disponibilité à l'intérieur de la transaction verrouillée.
4. Insertion de l'en-tête de réservation dans `reservations`.
5. Insertion en lot (*batch*) des chambres dans `reservation_rooms` avec figeage du tarif unitaire par nuit (`nightly_rate`).
6. Validation atomique : `conn.commit()`. En cas d'erreur ou de conflit : `conn.rollback()`.

### C. Machine à états des réservations
- `PENDING` $\rightarrow$ `CONFIRMED` ou `CANCELLED`
- `CONFIRMED` $\rightarrow$ `CHECKED_IN` ou `CANCELLED`
- `CHECKED_IN` $\rightarrow$ `CHECKED_OUT`
- `CANCELLED` et `CHECKED_OUT` sont des états terminaux.
- Lors du **Check-out**, toutes les chambres associées passent automatiquement à l'état ménage **`DIRTY`**.

---

## 8. Référence complète des endpoints REST (`/api/v1`)

### Authentification & Système

| Méthode | Endpoint | Description | Code succès |
|---|---|---|---|
| `GET` | `/api/v1/health` | Vérification de l'état de l'API | `200 OK` |
| `POST` | `/api/v1/auth/login` | Connexion et génération du token | `200 OK` |
| `POST` | `/api/v1/auth/logout` | Déconnexion et révocation de session | `200 OK` |

### Types de chambres (`/api/v1/room-types`)

| Méthode | Endpoint | Description | Code succès |
|---|---|---|---|
| `GET` | `/api/v1/room-types` | Liste de tous les types actifs | `200 OK` |
| `POST` | `/api/v1/room-types` | Créer un nouveau type de chambre | `201 Created` |
| `PUT` | `/api/v1/room-types/{id}` | Modifier un type de chambre | `200 OK` |

### Chambres (`/api/v1/rooms`)

| Méthode | Endpoint | Description | Code succès |
|---|---|---|---|
| `GET` | `/api/v1/rooms` | Liste de toutes les chambres actives | `200 OK` |
| `GET` | `/api/v1/rooms/{id}` | Détail d'une chambre par ID | `200 OK` |
| `POST` | `/api/v1/rooms` | Ajouter une chambre | `201 Created` |
| `PUT` | `/api/v1/rooms/{id}` | Mettre à jour une chambre (étage, statut) | `200 OK` |
| `DELETE` | `/api/v1/rooms/{id}` | Désactivation logique (Soft delete) | `204 No Content` |
| `GET` | `/api/v1/rooms/availability?checkIn=YYYY-MM-DD&checkOut=YYYY-MM-DD` | Chambres disponibles sur la période | `200 OK` |

### Clients (`/api/v1/customers`)

| Méthode | Endpoint | Description | Code succès |
|---|---|---|---|
| `GET` | `/api/v1/customers` | Liste des clients (ou filtre `?search=nom`) | `200 OK` |
| `GET` | `/api/v1/customers/{id}` | Détail d'un client par ID | `200 OK` |
| `POST` | `/api/v1/customers` | Ajouter un nouveau client | `201 Created` |
| `PUT` | `/api/v1/customers/{id}` | Modifier les informations d'un client | `200 OK` |
| `GET` | `/api/v1/customers/{id}/reservations` | Historique complet des réservations | `200 OK` |

### Réservations (`/api/v1/reservations`)

| Méthode | Endpoint | Description | Code succès |
|---|---|---|---|
| `GET` | `/api/v1/reservations` | Liste des réservations (ou `?status=...`) | `200 OK` |
| `GET` | `/api/v1/reservations/{id}` | Détail d'une réservation avec chambres | `200 OK` |
| `POST` | `/api/v1/reservations` | Créer une réservation multi-chambres | `201 Created` |
| `PUT` | `/api/v1/reservations/{id}` | Modifier les dates/occupants | `200 OK` |
| `POST` | `/api/v1/reservations/{id}/check-in` | Effectuer le check-in | `200 OK` |
| `POST` | `/api/v1/reservations/{id}/check-out` | Effectuer le check-out (chambres $\rightarrow$ DIRTY) | `200 OK` |
| `POST` | `/api/v1/reservations/{id}/cancel` | Annuler la réservation | `200 OK` |

### Dashboard (`/api/v1/dashboard`)

| Méthode | Endpoint | Description | Code succès |
|---|---|---|---|
| `GET` | `/api/v1/dashboard/summary` | Indicateurs clés d'occupation et arrivées | `200 OK` |

---

## 9. Exemples de requêtes et réponses JSON

### Créer une réservation (`POST /api/v1/reservations`)
**Corps de la requête :**
```json
{
  "customerId": 1,
  "createdByUserId": 1,
  "checkInDate": "2026-07-01",
  "checkOutDate": "2026-07-05",
  "adults": 2,
  "children": 1,
  "notes": "Lit bébé requis, arrivée tardive vers 20h",
  "roomIds": [1]
}
```

**Réponse HTTP `201 Created` :**
```json
{
  "id": 1,
  "reference": "RES-8A7F2D1E",
  "customerId": 1,
  "customerFirstName": "Mohamed",
  "customerLastName": "Ben Ali",
  "createdByUserId": 1,
  "checkInDate": "2026-07-01",
  "checkOutDate": "2026-07-05",
  "actualCheckInAt": null,
  "actualCheckOutAt": null,
  "status": "CONFIRMED",
  "adults": 2,
  "children": 1,
  "totalAmount": 400.00,
  "notes": "Lit bébé requis, arrivée tardive vers 20h",
  "rooms": [
    {
      "roomId": 1,
      "roomNumber": "101",
      "nightlyRate": 100.00
    }
  ],
  "createdAt": "2026-06-15T10:00:00",
  "updatedAt": "2026-06-15T10:00:00"
}
```

### Dashboard Summary (`GET /api/v1/dashboard/summary`)
**Réponse HTTP `200 OK` :**
```json
{
  "totalRooms": 25,
  "occupiedRooms": 18,
  "availableRooms": 7,
  "todayReservations": 14,
  "todayArrivals": 4,
  "todayDepartures": 3
}
```

### Format standardisé des erreurs (Ex. Conflit de date `409 Conflict`)
```json
{
  "status": 409,
  "error": "Conflict",
  "message": "La chambre ID 1 n'est pas disponible pour la période demandée."
}
```

---

## 10. Tests avec Postman

Une collection Postman prête à l'emploi est incluse dans le dossier `postman/` :
- Fichier : `postman/Hotel_Management_API.postman_collection.json`

### Utilisation :
1. Ouvrir Postman.
2. Cliquer sur **Import** et sélectionner le fichier JSON ci-dessus.
3. La variable de collection `baseUrl` est configurée par défaut à `http://localhost:8080/api/v1`.
4. Exécuter la requête `Login (Admin)` : un script de test sauvegarde automatiquement le token retourné dans la variable `authToken`.

---

## Frontend premium — Maison

L’application React/TypeScript se trouve dans [`frontend/`](frontend/README.md). Elle conserve le backend Java existant et consomme ses endpoints REST.

Sous Windows, lancer `start-frontend.cmd` depuis cette racine, puis ouvrir http://127.0.0.1:5173. Le bouton **Explorer la démonstration** permet de découvrir les écrans sans base de données ; les données fictives sont explicitement identifiées. Pour un usage réel, démarrer le backend et MySQL, puis se connecter.

Consulter [`frontend/README.md`](frontend/README.md) pour la configuration API, les commandes de build/tests et les limites serveur à traiter avant la production : autorisation par rôle, gestion du personnel et verrouillage des réservations lors des modifications de dates.