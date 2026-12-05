package tn.gestionhotel.hotel;

import tn.gestionhotel.hotel.config.DatabaseConnection;
import tn.gestionhotel.hotel.controller.*;
import tn.gestionhotel.hotel.dao.*;
import tn.gestionhotel.hotel.router.Router;
import tn.gestionhotel.hotel.service.*;

/**
 * Point d'entrée de l'application Hotel Management System.
 * Initialise les composants, vérifie la connexion MySQL et démarre le serveur HTTP.
 */
public class Main {

    private static final int PORT = 8080;

    public static void main(String[] args) {
        System.out.println("==============================================");
        System.out.println("   Hotel Management System — Démarrage");
        System.out.println("==============================================");

        try {
            // 1. Initialiser le schéma de la base de données
            System.out.println("\n[1/3] Initialisation du schéma de la base de données...");
            DatabaseConnection.initializeSchema();

            // 2. Vérifier la connexion MySQL
            System.out.println("[2/3] Vérification de la connexion MySQL...");
            if (!DatabaseConnection.testConnection()) {
                System.err.println("ERREUR : Impossible de se connecter à MySQL.");
                System.err.println("Vérifiez les variables d'environnement : DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD");
                System.exit(1);
            }
            System.out.println("Connexion MySQL établie avec succès.");

            // 3. Initialiser les composants (injection manuelle des dépendances)
            System.out.println("[3/3] Initialisation des composants...");

            // DAOs
            RoomTypeDAO roomTypeDAO = new RoomTypeDAO();
            RoomDAO roomDAO = new RoomDAO();
            CustomerDAO customerDAO = new CustomerDAO();
            ReservationDAO reservationDAO = new ReservationDAO();
            UserDAO userDAO = new UserDAO();

            // Services
            RoomTypeService roomTypeService = new RoomTypeService(roomTypeDAO);
            RoomService roomService = new RoomService(roomDAO, roomTypeDAO);
            CustomerService customerService = new CustomerService(customerDAO, reservationDAO);
            ReservationService reservationService = new ReservationService(reservationDAO, roomDAO, roomTypeDAO, customerDAO);
            AuthService authService = new AuthService(userDAO);
            DashboardService dashboardService = new DashboardService(roomDAO, reservationDAO);

            // Controllers
            RoomTypeController roomTypeController = new RoomTypeController(roomTypeService);
            RoomController roomController = new RoomController(roomService);
            CustomerController customerController = new CustomerController(customerService);
            ReservationController reservationController = new ReservationController(reservationService);
            DashboardController dashboardController = new DashboardController(dashboardService);
            AuthController authController = new AuthController(authService);

            // Router
            Router router = new Router(
                    roomController, roomTypeController, customerController,
                    reservationController, dashboardController,
                    authController, authService
            );

            // 4. Démarrer le serveur
            ApiServer apiServer = new ApiServer(PORT, router);
            apiServer.start();

            System.out.println("\n==============================================");
            System.out.println("   Serveur prêt ! Port : " + PORT);
            System.out.println("==============================================");

            // Hook d'arrêt propre
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\nArrêt du serveur...");
                apiServer.stop();
            }));

        } catch (Exception e) {
            System.err.println("ERREUR FATALE au démarrage : " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
