package tn.gestionhotel.hotel;

import com.sun.net.httpserver.HttpServer;
import tn.gestionhotel.hotel.router.Router;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

/**
 * Serveur HTTP intégré basé sur com.sun.net.httpserver.HttpServer.
 * Enregistre un contexte principal "/" délégant au Router.
 */
public class ApiServer {

    private final HttpServer server;
    private final int port;

    /**
     * Crée le serveur HTTP sur le port spécifié.
     *
     * @param port   Le port d'écoute
     * @param router Le routeur qui traite les requêtes
     */
    public ApiServer(int port, Router router) throws IOException {
        this.port = port;
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.server.createContext("/", router);
        // Pool de threads pour gérer les requêtes concurrentes
        this.server.setExecutor(Executors.newFixedThreadPool(10));
    }

    /** Démarre le serveur HTTP. */
    public void start() {
        server.start();
        System.out.println("Serveur HTTP démarré sur le port " + port);
        System.out.println("API disponible à : http://localhost:" + port + "/api/v1");
        System.out.println("Health check     : http://localhost:" + port + "/api/v1/health");
    }

    /** Arrête le serveur HTTP. */
    public void stop() {
        server.stop(0);
        System.out.println("Serveur HTTP arrêté.");
    }
}
