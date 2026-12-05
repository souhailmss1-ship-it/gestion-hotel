package tn.gestionhotel.hotel.config;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Collectors;

/**
 * Gestion centralisée de la connexion à la base de données MySQL.
 * Les paramètres sont lus depuis les variables d'environnement.
 */
public class DatabaseConnection {

    private static final String DEFAULT_HOST = "localhost";
    private static final String DEFAULT_PORT = "3306";
    private static final String DEFAULT_DATABASE = "hotel_management";

    private DatabaseConnection() {
        // Classe utilitaire, pas d'instanciation
    }

    /**
     * Crée et retourne une nouvelle connexion MySQL.
     * Les paramètres sont lus depuis les variables d'environnement :
     * - DB_HOST (défaut : localhost)
     * - DB_PORT (défaut : 3306)
     * - DB_NAME (défaut : hotel_management)
     * - DB_USER (obligatoire)
     * - DB_PASSWORD (obligatoire)
     */
    public static Connection getConnection() throws SQLException {
        String host = getEnv("DB_HOST", DEFAULT_HOST);
        String port = getEnv("DB_PORT", DEFAULT_PORT);
        String database = getEnv("DB_NAME", DEFAULT_DATABASE);
        String user = getEnv("DB_USER", null);
        String password = getEnv("DB_PASSWORD", null);

        if (user == null || user.isBlank()) {
            throw new SQLException("La variable d'environnement DB_USER n'est pas définie.");
        }
        if (password == null) {
            throw new SQLException("La variable d'environnement DB_PASSWORD n'est pas définie.");
        }

        String url = String.format(
                "jdbc:mysql://%s:%s/%s?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8",
                host, port, database
        );

        return DriverManager.getConnection(url, user, password);
    }

    /**
     * Tente d'obtenir une connexion pour vérifier que MySQL est accessible.
     * Retourne true si la connexion réussit, false sinon.
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn.isValid(5);
        } catch (SQLException e) {
            System.err.println("Échec de la connexion MySQL : " + e.getMessage());
            return false;
        }
    }

    /**
     * Initialise le schéma de la base de données à partir du fichier database.sql
     * présent dans les ressources du classpath.
     */
    public static void initializeSchema() {
        InputStream is = DatabaseConnection.class.getClassLoader().getResourceAsStream("database.sql");
        if (is == null) {
            System.err.println("Fichier database.sql introuvable dans les ressources.");
            return;
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is));
             Connection conn = getConnectionWithoutDatabase()) {

            String script = reader.lines().collect(Collectors.joining("\n"));

            // Séparer les instructions SQL par le délimiteur ';'
            String[] statements = script.split(";");
            try (Statement stmt = conn.createStatement()) {
                for (String sql : statements) {
                    String trimmed = sql.trim();
                    if (!trimmed.isEmpty() && !trimmed.startsWith("--")) {
                        stmt.execute(trimmed);
                    }
                }
            }
            System.out.println("Schéma de base de données initialisé avec succès.");

        } catch (Exception e) {
            System.err.println("Erreur lors de l'initialisation du schéma : " + e.getMessage());
        }
    }

    /**
     * Connexion sans spécifier de base de données (pour CREATE DATABASE).
     */
    private static Connection getConnectionWithoutDatabase() throws SQLException {
        String host = getEnv("DB_HOST", DEFAULT_HOST);
        String port = getEnv("DB_PORT", DEFAULT_PORT);
        String user = getEnv("DB_USER", null);
        String password = getEnv("DB_PASSWORD", null);

        if (user == null || user.isBlank()) {
            throw new SQLException("La variable d'environnement DB_USER n'est pas définie.");
        }
        if (password == null) {
            throw new SQLException("La variable d'environnement DB_PASSWORD n'est pas définie.");
        }

        String url = String.format(
                "jdbc:mysql://%s:%s/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8",
                host, port
        );

        return DriverManager.getConnection(url, user, password);
    }

    private static String getEnv(String key, String defaultValue) {
        String value = System.getenv(key);
        return (value != null && !value.isBlank()) ? value : defaultValue;
    }
}
